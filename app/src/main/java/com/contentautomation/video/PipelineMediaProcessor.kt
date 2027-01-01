package com.contentautomation.video

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.util.Locale
import java.util.UUID
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

/**
 * Real translation, Vietnamese speech synthesis and video/audio muxing for MuChi.
 * Audio transcription and text translation are routed through MuChi's existing AI server.
 * The user's saved Gemini key is sent only as a request header for transcription.
 */
class PipelineMediaProcessor(private val context: Context) {
    private val api = AiVideoServerClient()

    /**
     * Checks the actual media container and required streams, not just file size.
     * This lets pipeline retries reuse completed artifacts while rejecting partial files.
     */
    suspend fun hasRequiredStreams(file: File, requiredTypes: Set<String>): Boolean =
        withContext(Dispatchers.IO) {
            if (!file.isFile || file.length() <= 0L || requiredTypes.isEmpty()) {
                return@withContext false
            }
            runCatching {
                val info = FFprobeKit.getMediaInformation(file.absolutePath).mediaInformation
                    ?: return@runCatching false
                val presentTypes = info.streams.orEmpty().mapNotNull { it.type }.toSet()
                requiredTypes.all { it in presentTypes }
            }.getOrDefault(false)
        }

    /**
     * Runs FFmpeg asynchronously and cancels the native session when its coroutine is cancelled.
     * The post-registration active check closes the race where cancellation happens just
     * before the FFmpeg session reference is stored.
     */
    private suspend fun executeFfmpegCancellable(
        command: String
    ): com.arthenica.ffmpegkit.FFmpegSession =
        suspendCancellableCoroutine { continuation ->
            val sessionRef = AtomicReference<com.arthenica.ffmpegkit.FFmpegSession?>(null)
            val session = FFmpegKit.executeAsync(command) { completed ->
                if (continuation.isActive) continuation.resume(completed)
            }
            sessionRef.set(session)
            continuation.invokeOnCancellation {
                sessionRef.get()?.let { running ->
                    runCatching { FFmpegKit.cancel(running.sessionId) }
                }
            }
            if (!continuation.isActive) {
                runCatching { FFmpegKit.cancel(session.sessionId) }
            }
        }
    /**
     * Extracts a small mono audio track and transcribes Chinese speech with Gemini.
     * The API key is passed per request and is never written to logs or disk.
     */
    suspend fun transcribeChinese(video: File, geminiApiKey: String): String =
        withContext(Dispatchers.IO) {
            FfmpegKitCompatibility.requireSupported()
            require(geminiApiKey.isNotBlank()) { "Chưa có Gemini API key để nhận diện lời nói." }
            require(video.isFile && video.length() > 0L) { "Không tìm thấy video để nhận diện lời nói." }

            val sourceInfo = FFprobeKit.getMediaInformation(video.absolutePath).mediaInformation
                ?: error("Không đọc được thông tin video để nhận diện.")
            require(sourceInfo.streams?.any { it.type == "audio" } == true) {
                "Video không có âm thanh để nhận diện lời nói."
            }
            val duration = sourceInfo.duration?.toDoubleOrNull()
                ?: error("Không xác định được thời lượng video để chia đoạn nhận diện.")
            require(duration.isFinite() && duration > 0.0) { "Thời lượng video không hợp lệ." }

            // Five-minute mono audio chunks remain comfortably below the server upload limit.
            val chunkDurationSeconds = 300.0
            val chunkCount = kotlin.math.ceil(duration / chunkDurationSeconds).toInt()
            require(chunkCount in 1..120) { "Video quá dài để nhận diện trong một lượt (tối đa 10 giờ)." }

            val transcripts = mutableListOf<String>()
            for (index in 0 until chunkCount) {
                currentCoroutineContext().ensureActive()
                val startSeconds = index * chunkDurationSeconds
                val segmentSeconds = minOf(chunkDurationSeconds, duration - startSeconds)
                val audio = File.createTempFile(
                    "muchi-transcribe-${index + 1}-",
                    ".m4a",
                    video.absoluteFile.parentFile
                )
                try {
                    val escapedVideo = video.absolutePath.replace("'", "'\\''")
                    val escapedAudio = audio.absolutePath.replace("'", "'\\''")
                    val command = "-y -ss $startSeconds -i '$escapedVideo' -t $segmentSeconds -vn -ac 1 -ar 16000 -c:a aac -b:a 32k -f ipod '$escapedAudio'"
                    val extractSession = executeFfmpegCancellable(command)
                    if (!ReturnCode.isSuccess(extractSession.returnCode) || !audio.isFile || audio.length() <= 0L) {
                        throw IllegalStateException("Không tách được đoạn âm thanh ${index + 1}/$chunkCount: ${(extractSession.failStackTrace ?: "").take(240)}")
                    }
                    require(audio.length() <= 18L * 1024L * 1024L) { "Đoạn âm thanh ${index + 1} vượt giới hạn gửi Gemini." }
                    val extractedInfo = FFprobeKit.getMediaInformation(audio.absolutePath).mediaInformation
                        ?: error("Không xác minh được đoạn âm thanh ${index + 1}.")
                    require(extractedInfo.streams?.any { it.type == "audio" } == true) {
                        "Đoạn âm thanh ${index + 1} không có luồng âm thanh hợp lệ."
                    }
                    val transcript = api.transcribeAudio(audio, geminiApiKey).trim()
                    if (transcript.isNotBlank()) transcripts += transcript
                } finally {
                    audio.delete()
                }
            }
            require(transcripts.isNotEmpty()) { "Gemini không nhận diện được lời nói trong video." }
            transcripts.joinToString("\n")
        }
    /**
     * Creates translated SRT cues from short, timestamped source-audio windows.
     * Each cue is aligned to its extracted 15-second window; this is segment-level,
     * not word-level alignment.
     */
    suspend fun transcribeAndTranslateToSrt(
        video: File,
        geminiApiKey: String,
        apiKeys: Map<String, String>
    ): String = withContext(Dispatchers.IO) {
        FfmpegKitCompatibility.requireSupported()
        require(geminiApiKey.isNotBlank()) { "Chưa có Gemini API key để nhận diện lời nói." }
        require(apiKeys.values.any { it.isNotBlank() }) { "Chưa có API key dịch tiếng Việt." }
        require(video.isFile && video.length() > 0L) { "Không tìm thấy video để tạo phụ đề." }

        val sourceInfo = FFprobeKit.getMediaInformation(video.absolutePath).mediaInformation
            ?: error("Không đọc được thông tin video để tạo phụ đề.")
        require(sourceInfo.streams?.any { it.type == "audio" } == true) {
            "Video không có âm thanh để nhận diện lời nói."
        }
        val duration = sourceInfo.duration?.toDoubleOrNull()
            ?: error("Không xác định được thời lượng video.")
        require(duration.isFinite() && duration > 0.0) { "Thời lượng video không hợp lệ." }

        // Short windows provide real segment boundaries without inventing word timings.
        val chunkDurationSeconds = 15.0
        val chunkCount = kotlin.math.ceil(duration / chunkDurationSeconds).toInt()
        require(chunkCount in 1..120) {
            "Video dài hơn 30 phút. Hãy chia video thành các phần ngắn hơn để tạo phụ đề có mốc thời gian."
        }

        fun srtTime(seconds: Double): String {
            val totalMillis = (seconds * 1000.0).toLong().coerceAtLeast(0L)
            val hours = totalMillis / 3_600_000L
            val minutes = (totalMillis / 60_000L) % 60L
            val secs = (totalMillis / 1000L) % 60L
            val millis = totalMillis % 1000L
            return "%02d:%02d:%02d,%03d".format(hours, minutes, secs, millis)
        }

        fun wrapSubtitleLines(text: String, maxChars: Int = 42): String {
            require(maxChars > 0) { "Độ dài dòng phụ đề phải lớn hơn 0." }

            fun splitLongWord(word: String): List<String> {
                val parts = mutableListOf<String>()
                var part = StringBuilder()
                var index = 0
                while (index < word.length) {
                    val charCount = if (
                        Character.isHighSurrogate(word[index]) &&
                        index + 1 < word.length &&
                        Character.isLowSurrogate(word[index + 1])
                    ) 2 else 1
                    if (part.length + charCount > maxChars && part.isNotEmpty()) {
                        parts += part.toString()
                        part = StringBuilder()
                    }
                    part.append(word, index, index + charCount)
                    index += charCount
                }
                if (part.isNotEmpty()) parts += part.toString()
                return parts
            }

            return text.replace("\r\n", "\n").replace("\r", "\n")
                .split("\n")
                .joinToString("\n") { paragraph ->
                    val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                    val lines = mutableListOf<String>()
                    var line = StringBuilder()
                    for (word in words) {
                        val parts = if (word.length > maxChars) splitLongWord(word) else listOf(word)
                        for (part in parts) {
                            if (line.isNotEmpty() && line.length + 1 + part.length > maxChars) {
                                lines += line.toString()
                                line = StringBuilder()
                            }
                            if (line.isNotEmpty()) line.append(' ')
                            line.append(part)
                        }
                    }
                    if (line.isNotEmpty()) lines += line.toString()
                    lines.joinToString("\n")
                }
        }

        val cues = mutableListOf<String>()
        for (index in 0 until chunkCount) {
            currentCoroutineContext().ensureActive()
            val startSeconds = index * chunkDurationSeconds
            val endSeconds = minOf(duration, startSeconds + chunkDurationSeconds)
            val segmentSeconds = endSeconds - startSeconds
            val audio = File.createTempFile(
                "muchi-subtitle-${index + 1}-",
                ".m4a",
                video.absoluteFile.parentFile
            )
            try {
                val escapedVideo = video.absolutePath.replace("'", "'\\''")
                val escapedAudio = audio.absolutePath.replace("'", "'\\''")
                val command = "-y -ss $startSeconds -i '$escapedVideo' -t $segmentSeconds -vn -ac 1 -ar 16000 -c:a aac -b:a 32k -f ipod '$escapedAudio'"
                val extractSession = executeFfmpegCancellable(command)
                if (!ReturnCode.isSuccess(extractSession.returnCode) || !audio.isFile || audio.length() <= 0L) {
                    throw IllegalStateException("Không tách được đoạn âm thanh ${index + 1}/$chunkCount.")
                }
                require(audio.length() <= 18L * 1024L * 1024L) {
                    "Đoạn âm thanh ${index + 1} vượt giới hạn gửi Gemini."
                }
                val extractedInfo = FFprobeKit.getMediaInformation(audio.absolutePath).mediaInformation
                    ?: error("Không xác minh được đoạn âm thanh ${index + 1}.")
                require(extractedInfo.streams?.any { it.type == "audio" } == true) {
                    "Đoạn âm thanh ${index + 1} không có luồng âm thanh hợp lệ."
                }

                val source = api.transcribeAudio(audio, geminiApiKey).trim()
                if (source.isNotBlank()) {
                    val translated = translateToVietnamese(source, apiKeys).trim()
                    if (translated.isNotBlank()) {
                        cues += buildString {
                            append(cues.size + 1)
                            append('\n')
                            append(srtTime(startSeconds))
                            append(" --> ")
                            append(srtTime(endSeconds))
                            append('\n')
                            append(wrapSubtitleLines(translated.trim()))
                        }
                    }
                }
            } finally {
                audio.delete()
            }
        }
        require(cues.isNotEmpty()) { "Không nhận diện được lời nói để tạo phụ đề." }
        cues.joinToString("\n\n") + "\n"
    }

    suspend fun translateToVietnamese(
        sourceText: String,
        apiKeys: Map<String, String>
    ): String = withContext(Dispatchers.IO) {
        val input = sourceText.trim()
        require(input.isNotBlank()) { "Nội dung nguồn đang trống." }
        require(apiKeys.values.any { it.isNotBlank() }) {
            "Chưa có API key. Vào Cài đặt → API để kết nối ít nhất một nhà cung cấp."
        }

        // Keep each request below the server chat limit without silently dropping transcript text.
        val maxChunkLength = 4500
        val chunks = mutableListOf<String>()
        var remaining = input
        while (remaining.isNotEmpty()) {
            if (remaining.length <= maxChunkLength) {
                chunks += remaining
                break
            }
            val window = remaining.substring(0, maxChunkLength)
            val newline = window.lastIndexOf("\n")
            val space = window.lastIndexOf(' ')
            val splitAt = when {
                newline >= maxChunkLength / 2 -> newline
                space >= maxChunkLength / 2 -> space
                else -> maxChunkLength
            }
            chunks += remaining.substring(0, splitAt).trim()
            remaining = remaining.substring(splitAt).trimStart()
        }

        val translations = mutableListOf<String>()
        for ((index, chunk) in chunks.withIndex()) {
            currentCoroutineContext().ensureActive()
            val result = api.sendChat(
                message = "Hãy dịch nội dung tiếng Trung sau sang tiếng Việt tự nhiên, đúng ngữ cảnh. " +
                    "Chỉ trả về bản dịch, không giải thích, không thêm lời dẫn. Giữ nguyên tên riêng và con số. " +
                    "Đây là phần ${index + 1}/${chunks.size}; chỉ dịch nội dung được cung cấp.\n\n" +
                    chunk,
                apiKeys = apiKeys
            )
            require(result.message.isNotBlank()) {
                "Máy chủ AI không trả về bản dịch phần ${index + 1}."
            }
            translations += result.message.trim()
        }
        translations.joinToString("\n")
    }
    suspend fun synthesizeVietnamese(text: String, output: File) {
        require(text.isNotBlank()) { "Nội dung giọng đọc đang trống." }
        val outputDirectory = output.absoluteFile.parentFile
            ?: throw IllegalArgumentException("Không xác định được thư mục lưu giọng đọc.")
        require(outputDirectory.isDirectory || outputDirectory.mkdirs()) {
            "Không thể tạo thư mục lưu giọng đọc."
        }
        require(outputDirectory.canWrite()) { "Không có quyền ghi tệp giọng đọc." }

        val temporaryOutput = File(
            outputDirectory,
            output.nameWithoutExtension + ".tts-" + UUID.randomUUID() + ".tmp"
        )
        require(!temporaryOutput.exists()) { "Không tạo được tên tệp TTS tạm." }

        try {
            withContext(Dispatchers.Main.immediate) {
                suspendCancellableCoroutine<Unit> { continuation ->
                    val engineRef = AtomicReference<TextToSpeech?>(null)
                    val finished = java.util.concurrent.atomic.AtomicBoolean(false)

                    fun closeEngine() {
                        engineRef.getAndSet(null)?.let { tts ->
                            runCatching { tts.stop() }
                            runCatching { tts.shutdown() }
                        }
                    }

                    fun finish(error: Throwable?) {
                        if (!finished.compareAndSet(false, true)) return
                        closeEngine()
                        if (continuation.isActive) {
                            if (error == null) continuation.resume(Unit)
                            else continuation.resumeWith(Result.failure(error))
                        }
                    }

                    continuation.invokeOnCancellation {
                        finished.set(true)
                        closeEngine()
                        temporaryOutput.delete()
                    }

                    val createdEngine = TextToSpeech(context) { status ->
                        val tts = engineRef.get()
                        if (finished.get() || !continuation.isActive) {
                            closeEngine()
                            return@TextToSpeech
                        }
                        if (status != TextToSpeech.SUCCESS || tts == null) {
                            finish(IllegalStateException("Không khởi tạo được bộ đọc văn bản Android."))
                            return@TextToSpeech
                        }

                        val languageStatus = tts.setLanguage(Locale("vi", "VN"))
                        if (languageStatus == TextToSpeech.LANG_MISSING_DATA ||
                            languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
                            finish(IllegalStateException(
                                "Điện thoại chưa có giọng đọc tiếng Việt. Hãy cài dữ liệu Text-to-Speech tiếng Việt trong cài đặt Android."
                            ))
                            return@TextToSpeech
                        }

                        val utteranceId = "muchi-${UUID.randomUUID()}"
                        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(id: String?) = Unit

                            override fun onDone(id: String?) {
                                if (id != utteranceId || finished.get()) return
                                if (temporaryOutput.isFile && temporaryOutput.length() > 0L) {
                                    finish(null)
                                } else {
                                    finish(IllegalStateException(
                                        "Android TTS kết thúc nhưng không tạo được tệp âm thanh."
                                    ))
                                }
                            }

                            override fun onError(id: String?) {
                                if (id == utteranceId) {
                                    finish(IllegalStateException("Không tạo được giọng đọc tiếng Việt."))
                                }
                            }

                            override fun onError(id: String?, errorCode: Int) {
                                if (id == utteranceId) {
                                    finish(IllegalStateException("TTS báo lỗi mã $errorCode."))
                                }
                            }
                        })

                        val result = tts.synthesizeToFile(
                            text,
                            Bundle(),
                            temporaryOutput,
                            utteranceId
                        )
                        if (result != TextToSpeech.SUCCESS) {
                            finish(IllegalStateException(
                                "Không thể bắt đầu tạo tệp giọng đọc (mã $result)."
                            ))
                        }
                    }
                    engineRef.set(createdEngine)
                    if (finished.get() || !continuation.isActive) {
                        closeEngine()
                    }
                }
            }

            require(temporaryOutput.isFile && temporaryOutput.length() > 0L) {
                "Không tìm thấy tệp giọng đọc sau khi tạo."
            }
            try {
                Files.move(
                    temporaryOutput.toPath(),
                    output.canonicalFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: Exception) {
                Files.move(
                    temporaryOutput.toPath(),
                    output.canonicalFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
            }
        } catch (error: Exception) {
            temporaryOutput.delete()
            throw error
        }
    }

    suspend fun mergeVideoAndVoice(video: File, voice: File, output: File) =
        withContext(Dispatchers.IO) {
            FfmpegKitCompatibility.requireSupported()
            require(video.isFile && video.length() > 0L) { "Không tìm thấy video đã tối ưu." }
            require(voice.isFile && voice.length() > 0L) { "Không tìm thấy âm thanh tiếng Việt." }

            val outputPath = output.canonicalFile
            require(outputPath != video.canonicalFile && outputPath != voice.canonicalFile) {
                "Tệp xuất không được trùng với video hoặc âm thanh nguồn."
            }
            val outputDirectory = output.absoluteFile.parentFile
            require(outputDirectory.isDirectory || outputDirectory.mkdirs()) {
                "Không thể tạo thư mục lưu video thuyết minh."
            }
            require(outputDirectory.canWrite()) {
                "Không có quyền ghi vào thư mục lưu video thuyết minh."
            }

            val temporaryOutput = File(
                outputDirectory,
                "${output.nameWithoutExtension}.merge-${UUID.randomUUID()}.mp4"
            )
            require(!temporaryOutput.exists()) { "Không tạo được tên tệp tạm để ghép giọng đọc." }

            fun q(file: File): String = "'" + file.absolutePath.replace("'", "'\\''") + "'"
            val command = listOf(
                "-y",
                "-i ${q(video)}",
                "-i ${q(voice)}",
                "-map 0:v:0",
                "-map 1:a:0",
                "-c:v copy",
                "-c:a aac",
                "-b:a 192k",
                "-af apad",
                "-shortest",
                "-movflags +faststart",
                q(temporaryOutput)
            ).joinToString(" ")

            try {
                val session = suspendCancellableCoroutine { continuation ->
                    val sessionRef = AtomicReference<com.arthenica.ffmpegkit.FFmpegSession?>(null)
                    val activeSession = FFmpegKit.executeAsync(command) { completed ->
                        if (continuation.isActive) continuation.resume(completed)
                    }
                    sessionRef.set(activeSession)
                    continuation.invokeOnCancellation {
                        sessionRef.get()?.let { running ->
                            runCatching { FFmpegKit.cancel(running.sessionId) }
                        }
                    }
                    if (!continuation.isActive) {
                        runCatching { FFmpegKit.cancel(activeSession.sessionId) }
                    }
                }

                if (!ReturnCode.isSuccess(session.returnCode) ||
                    !temporaryOutput.isFile || temporaryOutput.length() <= 0L) {
                    val detail = session.failStackTrace ?: session.allLogsAsString
                    throw IllegalStateException(
                        "Ghép giọng Việt vào video thất bại: ${detail.take(500)}"
                    )
                }

                runCatching {
                    Files.move(
                        temporaryOutput.toPath(),
                        outputPath.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                    )
                }.recoverCatching {
                    Files.move(
                        temporaryOutput.toPath(),
                        outputPath.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                    )
                }.getOrThrow()
            } catch (error: Exception) {
                temporaryOutput.delete()
                throw error
            }
        }
}
