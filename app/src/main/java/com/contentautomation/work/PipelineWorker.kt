package com.contentautomation.work

import android.content.Context
import android.net.Uri
import androidx.work.*
import com.contentautomation.ContentAutomationApp
import com.contentautomation.data.db.entity.*
import com.contentautomation.video.MediaStoreSaver
import com.contentautomation.video.PipelineMediaProcessor
import com.contentautomation.video.VideoCompressor
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

class PipelineWorker(
    ctx: Context,
    params: WorkerParameters
) : CoroutineWorker(ctx, params) {

    companion object {
        const val KEY_JOB_ID = "pipeline_job_id"

        private fun uniqueWorkName(jobId: String) = "pipeline_$jobId"

        fun enqueue(context: Context, jobId: String) {
            val request = OneTimeWorkRequestBuilder<PipelineWorker>()
                .setInputData(workDataOf(KEY_JOB_ID to jobId))
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                uniqueWorkName(jobId),
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request
            )
        }

        /**
         * Re-enqueues persisted pipeline jobs that have no active WorkManager request.
         * A RUNNING database row is reset only after WorkManager confirms that its
         * unique work is no longer ENQUEUED, BLOCKED, or RUNNING.
         */
        suspend fun reconcilePending(context: Context) {
            val app = context.applicationContext as ContentAutomationApp
            val workManager = WorkManager.getInstance(context)
            val jobs = app.database.pipelineJobDao().findRecoverable()

            for (job in jobs) {
                val infos = workManager.getWorkInfosForUniqueWork(uniqueWorkName(job.id)).get(10, TimeUnit.SECONDS)
                val hasActiveWork = infos.any { info ->
                    info.state == WorkInfo.State.ENQUEUED ||
                        info.state == WorkInfo.State.BLOCKED ||
                        info.state == WorkInfo.State.RUNNING
                }
                if (hasActiveWork) continue

                if (job.status == PipelineStatus.RUNNING) {
                    app.database.pipelineJobDao().update(
                        job.copy(
                            status = PipelineStatus.PENDING,
                            error = "Đã khôi phục tác vụ bị gián đoạn khi ứng dụng khởi động.",
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
                enqueue(context, job.id)
            }
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as ContentAutomationApp
        val db = app.database
        val dao = db.pipelineJobDao()
        val jobId = inputData.getString(KEY_JOB_ID)
            ?: return@withContext Result.failure()
        val job = dao.findById(jobId) ?: return@withContext Result.failure()
        val video = db.sourceVideoDao().findById(job.sourceVideoId)
            ?: return@withContext Result.failure()

        val workDir = File(applicationContext.filesDir, "MuChi/${video.id}").apply { mkdirs() }
        val processor = PipelineMediaProcessor(applicationContext)

        suspend fun next(stage: PipelineStage, message: String) {
            dao.update(job.copy(
                stage = stage,
                status = PipelineStatus.PENDING,
                retries = 0,
                error = message,
                updatedAt = System.currentTimeMillis()
            ))
            enqueue(applicationContext, job.id)
        }

        try {
            if (!app.awaitMediaEngines()) {
                throw IllegalStateException(
                    ContentAutomationApp.engineInitializationError
                        ?: "Bộ máy tải và xử lý video chưa sẵn sàng."
                )
            }

            dao.update(job.copy(
                status = PipelineStatus.RUNNING,
                error = "Đang thực hiện: ${job.stage.name}",
                updatedAt = System.currentTimeMillis()
            ))

            when (job.stage) {
                PipelineStage.DOWNLOAD -> {
                    db.sourceVideoDao().updateStatus(video.id, VideoStatus.DOWNLOADING.name)
                    // Reuse a completed download after process death instead of fetching it again.
                    val existingDownload = findOriginalVideo(workDir)
                        ?.takeIf { processor.hasRequiredStreams(it, setOf("video")) }
                    if (existingDownload == null) {
                        val serverFile = File(workDir, "server-source.mp4")
                        val outputTemplate = File(workDir, "source.%(ext)s").absolutePath

                        val downloadedByServer = try {
                            com.contentautomation.video.AiVideoServerClient()
                                .downloadVideo(video.sourceUrl, serverFile)
                            processor.hasRequiredStreams(serverFile, setOf("video"))
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            serverFile.delete()
                            false
                        }

                        if (!downloadedByServer) {
                            val sourceAccount = db.sourceAccountDao().findById(video.sourceAccountId)
                            val sessionCookie = sourceAccount?.let { account ->
                                app.prefs.getSecret("platform_cookie_${account.platform.lowercase()}")
                            }
                            YoutubeDL.getInstance().execute(
                                YoutubeDLRequest(video.sourceUrl).apply {
                                    if (!sessionCookie.isNullOrBlank()) {
                                        addOption("--add-headers", "Cookie: $sessionCookie")
                                    }
                                    addOption("--no-playlist")
                                    addOption("-o", outputTemplate)
                                    addOption("-f", "best")
                                }
                            )
                        }
                    }

                    val downloaded = findOriginalVideo(workDir)
                        ?.takeIf { processor.hasRequiredStreams(it, setOf("video")) }
                        ?: throw IllegalStateException("Tải video thất bại: không tìm thấy tệp video hợp lệ.");

                    db.sourceVideoDao().updateStatus(video.id, VideoStatus.PROCESSING_VIDEO.name)
                    next(PipelineStage.ANALYZE, "Đã tải video không logo, lưu vào điện thoại và đưa vào hàng đợi sao lưu Drive.")
                }

                PipelineStage.ANALYZE -> {
                    val source = findOriginalVideo(workDir)
                        ?: throw IllegalStateException("Không tìm thấy video gốc đã tải.")
                    val optimized = File(workDir, "optimized-source.mp4")
                    if (!processor.hasRequiredStreams(optimized, setOf("video"))) {
                        val result = VideoCompressor(applicationContext)
                            .compressKeepQuality(Uri.fromFile(source), optimized)
                        if (!result.success ||
                            !processor.hasRequiredStreams(optimized, setOf("video"))) {
                            throw IllegalStateException(result.errorMessage ?: "Không thể tối ưu video nguồn.")
                        }
                    }
                    val sourceDisplayName = "MuChi_Goc_${video.id.take(8)}.mp4"
                    val sourceUri = MediaStoreSaver(applicationContext)
                        .saveVideoToGallery(optimized, sourceDisplayName)
                    // The gallery save is the primary result. Keep the stage transition and
                    // backup enqueue together so cancellation cannot leave ANALYZE to save a
                    // second copy on the next run.
                    withContext(NonCancellable) {
                        val backupQueued = try {
                            DriveBackupWorker.enqueue(
                                applicationContext,
                                sourceUri,
                                sourceDisplayName,
                                "video_${video.id}_source"
                            )
                            true
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            false
                        }
                        val message = if (backupQueued) {
                            "Đã tối ưu video, lưu vào thư viện và đưa vào hàng đợi sao lưu Drive."
                        } else {
                            "Đã lưu video nguồn vào thư viện; không thể xếp hàng sao lưu Drive, có thể thử lại sau."
                        }
                        next(PipelineStage.SPEECH_TO_TEXT, message)
                    }
                }

                PipelineStage.SPEECH_TO_TEXT -> {
                    val optimized = File(workDir, "optimized-source.mp4")
                    if (!optimized.exists() || optimized.length() <= 0L) {
                        throw IllegalStateException("Không tìm thấy video đã tối ưu để nhận diện lời nói.")
                    }
                    val geminiKey = app.prefs.getSecret("ai_api_gemini")
                    val metadataText = listOfNotNull(
                        video.title?.takeIf { it.isNotBlank() },
                        video.descriptionZh?.takeIf { it.isNotBlank() }
                    ).joinToString("\n")

                    val transcriptFile = File(workDir, "transcript-zh.txt")
                    val cachedTranscript = transcriptFile.takeIf { it.isFile && it.length() > 0L }
                        ?.readText(Charsets.UTF_8)?.trim().orEmpty()
                    val transcript = if (cachedTranscript.isNotBlank()) {
                        cachedTranscript
                    } else if (!geminiKey.isNullOrBlank()) {
                        processor.transcribeChinese(optimized, geminiKey)
                    } else {
                        metadataText
                    }
                    if (transcript.isBlank()) {
                        throw IllegalStateException("Chưa có Gemini API để nhận diện lời nói và tài khoản nguồn cũng không có tiêu đề/mô tả. Hãy kết nối Gemini trong Cài đặt → API.")
                    }
                    if (cachedTranscript.isBlank()) {
                        transcriptFile.writeText(transcript, Charsets.UTF_8)
                    }
                    val statusMessage = if (geminiKey.isNullOrBlank()) {
                        "Chưa cấu hình Gemini: dùng tiêu đề/mô tả nguồn thay cho lời thoại."
                    } else {
                        "Đã nhận diện lời nói bằng Gemini."
                    }
                    next(PipelineStage.TRANSLATE, statusMessage)
                }

                PipelineStage.TRANSLATE -> {
                    db.sourceVideoDao().updateStatus(video.id, VideoStatus.TRANSLATING.name)
                    val transcriptFile = File(workDir, "transcript-zh.txt")
                    val sourceText = if (transcriptFile.exists()) {
                        transcriptFile.readText(Charsets.UTF_8).trim()
                    } else {
                        listOfNotNull(
                            video.title?.takeIf { it.isNotBlank() },
                            video.descriptionZh?.takeIf { it.isNotBlank() }
                        ).joinToString("\n")
                    }
                    if (sourceText.isBlank()) {
                        throw IllegalStateException("Không có lời thoại hoặc nội dung nguồn để dịch sang tiếng Việt.")
                    }

                    val keys = listOf("gemini", "openrouter", "deepseek").mapNotNull { provider ->
                        app.prefs.getSecret("ai_api_$provider")
                            ?.takeIf { it.isNotBlank() }
                            ?.let { provider to it }
                    }.toMap()

                    val translatedFile = File(workDir, "translated-vi.txt")
                    val cachedTranslation = translatedFile
                        .takeIf { it.isFile && it.length() > 0L }
                        ?.readText(Charsets.UTF_8)?.trim().orEmpty()
                    val translated = if (cachedTranslation.isNotBlank()) {
                        cachedTranslation
                    } else {
                        processor.translateToVietnamese(sourceText, keys).also {
                            translatedFile.writeText(it, Charsets.UTF_8)
                        }
                    }

                    val processedDao = db.processedVideoDao()
                    val existing = processedDao.findBySourceId(video.id)
                    val row = if (existing == null) {
                        ProcessedVideo(
                            sourceVideoId = video.id,
                            originalPath = findOriginalVideo(workDir)?.absolutePath,
                            descriptionVi = translated,
                            status = VideoStatus.TRANSLATING.name
                        )
                    } else {
                        existing.copy(descriptionVi = translated, status = VideoStatus.TRANSLATING.name)
                    }
                    processedDao.insert(row)
                    next(PipelineStage.TTS, "Đã dịch nội dung. Chờ tạo giọng đọc tiếng Việt.")
                }

                PipelineStage.TTS -> {
                    val translatedFile = File(workDir, "translated-vi.txt")
                    if (!translatedFile.exists() || translatedFile.length() == 0L) {
                        throw IllegalStateException("Không tìm thấy bản dịch tiếng Việt để tạo giọng đọc.")
                    }
                    val translatedText = translatedFile.readText(Charsets.UTF_8).trim()
                    if (translatedText.isBlank()) {
                        throw IllegalStateException("Bản dịch tiếng Việt đang trống, không thể tạo giọng đọc.")
                    }
                    val voice = File(workDir, "voice-vi.wav")
                    if (!processor.hasRequiredStreams(voice, setOf("audio"))) {
                        processor.synthesizeVietnamese(translatedText, voice)
                    }
                    next(PipelineStage.MERGE, "Đã tạo giọng đọc tiếng Việt.")
                }

                PipelineStage.MERGE -> {
                    val optimized = File(workDir, "optimized-source.mp4")
                    val voice = File(workDir, "voice-vi.wav")
                    val dubbed = File(workDir, "muchi-vietnamese.mp4")
                    if (!processor.hasRequiredStreams(dubbed, setOf("video", "audio"))) {
                        processor.mergeVideoAndVoice(optimized, voice, dubbed)
                    }
                    if (!processor.hasRequiredStreams(dubbed, setOf("video", "audio"))) {
                        throw IllegalStateException("Video sau khi ghép chưa có đủ luồng hình ảnh và âm thanh.")
                    }
                    next(PipelineStage.EXPORT, "Đã ghép giọng đọc tiếng Việt vào video.")
                }

                PipelineStage.EXPORT -> {
                    val dubbed = File(workDir, "muchi-vietnamese.mp4")
                    if (!dubbed.exists() || dubbed.length() <= 0L) {
                        throw IllegalStateException("Không tìm thấy video đã ghép tiếng Việt để xuất.")
                    }

                    val processedDisplayName = "MuChi_VI_${video.id.take(8)}.mp4"
                    val savedUri = MediaStoreSaver(applicationContext)
                        .saveVideoToGallery(dubbed, processedDisplayName)
                    // Persist the successful gallery export before queuing optional cloud backup.
                    // NonCancellable prevents a stop between save and checkpoint from exporting
                    // another duplicate when WorkManager retries this stage.
                    withContext(NonCancellable) {
                        val processedDao = db.processedVideoDao()
                        val existing = processedDao.findBySourceId(video.id)
                        val translated = File(workDir, "translated-vi.txt")
                            .takeIf { it.exists() }?.readText(Charsets.UTF_8)
                        val row = if (existing == null) {
                            ProcessedVideo(
                                sourceVideoId = video.id,
                                originalPath = findOriginalVideo(workDir)?.absolutePath,
                                processedPath = dubbed.absolutePath,
                                descriptionVi = translated,
                                status = VideoStatus.SAVED_TO_PHONE.name
                            )
                        } else {
                            existing.copy(
                                processedPath = dubbed.absolutePath,
                                descriptionVi = translated ?: existing.descriptionVi,
                                status = VideoStatus.SAVED_TO_PHONE.name
                            )
                        }
                        processedDao.insert(row)
                        db.sourceVideoDao().updateStatus(video.id, VideoStatus.SAVED_TO_PHONE.name)

                        val backupQueued = try {
                            DriveBackupWorker.enqueue(
                                applicationContext,
                                savedUri,
                                processedDisplayName,
                                "video_${video.id}_processed"
                            )
                            true
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            false
                        }
                        val message = if (backupQueued) {
                            "Đã xuất video vào thư viện và đưa vào hàng đợi sao lưu Drive: $savedUri"
                        } else {
                            "Đã xuất video vào thư viện; không thể xếp hàng sao lưu Drive: $savedUri"
                        }
                        next(PipelineStage.VERIFY, message)
                    }
                }

                PipelineStage.VERIFY -> {
                    val output = File(workDir, "muchi-vietnamese.mp4")
                    if (!processor.hasRequiredStreams(output, setOf("video", "audio"))) {
                        throw IllegalStateException("Kiểm tra sau xuất thất bại: video không tồn tại, bị lỗi hoặc thiếu luồng hình ảnh/âm thanh.")
                    }
                    dao.update(job.copy(
                        status = PipelineStatus.DONE,
                        retries = 0,
                        error = "Hoàn tất: video đã có bản dịch và giọng đọc tiếng Việt, đã ghép và lưu vào thư viện điện thoại.",
                        updatedAt = System.currentTimeMillis()
                    ))
                    db.sourceVideoDao().updateStatus(video.id, VideoStatus.SAVED_TO_PHONE.name)
                }

                PipelineStage.SUBTITLE, PipelineStage.UPLOAD -> {
                    throw IllegalStateException(
                        "Công đoạn ${job.stage} chưa được bật trong quy trình hiện tại; video không bị đánh dấu hoàn thành giả."
                    )
                }
            }

            Result.success()
        } catch (e: CancellationException) {
            // The coroutine is already cancelled; use a non-cancellable context so the
            // pending checkpoint is not lost before WorkManager retries the job.
            withContext(NonCancellable) {
                dao.update(job.copy(
                    status = PipelineStatus.PENDING,
                    updatedAt = System.currentTimeMillis()
                ))
            }
            throw e
        } catch (e: Exception) {
            val retryCount = job.retries + 1
            val failedPermanently = retryCount >= 3
            dao.update(job.copy(
                status = if (failedPermanently) PipelineStatus.FAILED else PipelineStatus.PENDING,
                retries = retryCount,
                error = e.message ?: "Lỗi không xác định.",
                updatedAt = System.currentTimeMillis()
            ))
            db.sourceVideoDao().updateStatusError(
                video.id,
                if (failedPermanently) VideoStatus.FAILED.name else VideoStatus.RETRY_PENDING.name,
                e.message
            )
            if (failedPermanently) Result.failure() else Result.retry()
        }
    }

    private fun findOriginalVideo(directory: File): File? =
        directory.listFiles()
            ?.filter {
                it.isFile &&
                    (it.name == "server-source.mp4" || it.name.startsWith("source.")) &&
                    !it.name.endsWith(".part") &&
                    it.length() > 0L
            }
            ?.maxByOrNull { it.lastModified() }
}
