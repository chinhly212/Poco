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
     * Extracts a small mono audio track and transcribes Chinese speech with Gemini.
     * The API key is passed per request and is never written to logs or disk.
     */
    suspend fun transcribeChinese(video: File, geminiApiKey: String): String =
        withContext(Dispatchers.IO) {
            FfmpegKitCompatibility.requireSupported()
            require(geminiApiKey.isNotBlank()) { "Chưa có Gemini API key để nhận diện lời nói." }
            require(video.exists() && video.length() > 0L) { "Không tìm thấy video để nhận diện lời nói." }

            val sourceInfo = FFprobeKit.getMediaInformation(video.absolutePath).mediaInformation
                ?: error("Không đọc được thông tin video để nhận diện.")
            require(sourceInfo.streams?.any { it.type == "audio" } == true) {
                "Video không có âm thanh để nhận diện lời nói."
            }

            val audio = File.createTempFile(
                "muchi-source-audio-",
                ".m4a",
                video.absoluteFile.parentFile
            )
            try {
                val escapedVideo = video.absolutePath.replace("'", "'\\''")
                val escapedAudio = audio.absolutePath.replace("'", "'\\''")
                val command = "-y -i '$escapedVideo' -vn -ac 1 -ar 16000 -c:a aac -b:a 32k -f ipod '$escapedAudio'"
                val extractSession = FFmpegKit.execute(command)
                if (!ReturnCode.isSuccess(extractSession.returnCode) ||
                    !audio.exists() || audio.length() <= 0L) {
                    throw IllegalStateException("Không tách được âm thanh để nhận diện: ${(extractSession.failStackTrace ?: "").take(300)}")
                }
                val extractedInfo = FFprobeKit.getMediaInformation(audio.absolutePath).mediaInformation
                    ?: error("Không xác minh được âm thanh đã tách.")
                require(extractedInfo.streams?.any { it.type == "audio" } == true) {
                    "Tệp âm thanh tách ra không có luồng âm thanh hợp lệ."
                }
                if (audio.length() > 18L * 1024L * 1024L) {
                    throw IllegalStateException("Âm thanh vượt giới hạn gửi trực tiếp Gemini. Hãy dùng video ngắn hơn.")
                }

                api.transcribeAudio(audio, geminiApiKey)
            } finally {
                audio.delete()
            }
        }

    suspend fun translateToVietnamese(
        sourceText: String,
        apiKeys: Map<String, String>
    ): String = withContext(Dispatchers.IO) {
        val input = sourceText.trim().take(7000)
        require(input.isNotBlank()) { "Nội dung nguồn đang trống." }
        require(apiKeys.values.any { it.isNotBlank() }) {
            "Chưa có API key. Vào Cài đặt → API để kết nối ít nhất một nhà cung cấp."
        }

        // Route translation through MuChi's existing AI server instead of
        // calling the DeepSeek vendor endpoint directly from the editor.
        val result = api.sendChat(
            message = "Hãy dịch nội dung tiếng Trung sau sang tiếng Việt tự nhiên, đúng ngữ cảnh. " +
                "Chỉ trả về bản dịch, không giải thích, không thêm lời dẫn. Giữ nguyên tên riêng và con số.\n\n" +
                input,
            apiKeys = apiKeys
        )
        require(result.message.isNotBlank()) { "Máy chủ AI không trả về bản dịch." }
        result.message.trim()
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
