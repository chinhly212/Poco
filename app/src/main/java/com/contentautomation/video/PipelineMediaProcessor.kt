package com.contentautomation.video

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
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
            require(video.exists() && video.length() > 0L) { "Không tìm thấy video để nhận diện lời nói." }

            val model = OfflineSpeechModelManager(context).verifiedWhisperModel()
            val offline = model != null
            val audio = File(
                video.parentFile,
                if (offline) "source-audio-16k-f32le.pcm" else "source-audio.m4a"
            )
            if (audio.exists()) audio.delete()
            try {
                val escapedVideo = video.absolutePath.replace("'", "'\\''")
                val escapedAudio = audio.absolutePath.replace("'", "'\\''")
                val command = if (offline) {
                    "-y -i '$escapedVideo' -vn -ac 1 -ar 16000 -acodec pcm_f32le -f f32le '$escapedAudio'"
                } else {
                    "-y -i '$escapedVideo' -vn -ac 1 -ar 16000 -c:a aac -b:a 32k -f ipod '$escapedAudio'"
                }
                val extractSession = FFmpegKit.execute(command)
                if (!ReturnCode.isSuccess(extractSession.returnCode) ||
                    !audio.exists() || audio.length() <= 0L) {
                    throw IllegalStateException(
                        "Không tách được âm thanh để nhận diện: ${(extractSession.failStackTrace ?: "").take(300)}"
                    )
                }

                if (offline) {
                    // The model is checksum-verified immediately before use.
                    WhisperNative.transcribe(model!!, audio)
                } else {
                    require(geminiApiKey.isNotBlank()) {
                        "Chưa có model Whisper ngoại tuyến và chưa cấu hình Gemini API key."
                    }
                    if (audio.length() > 18L * 1024L * 1024L) {
                        throw IllegalStateException(
                            "Âm thanh vượt giới hạn gửi trực tiếp Gemini. Hãy tải gói Whisper trong Cài đặt → Các gói dữ liệu."
                        )
                    }
                    api.transcribeAudio(audio, geminiApiKey)
                }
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
        val geminiKey = apiKeys["gemini"]?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Cần cấu hình Gemini API trong Cài đặt để dịch nội dung.")

        // Keep translation on the user's explicitly selected Gemini provider.
        // Do not silently fall back to OpenRouter or DeepSeek.
        val result = api.sendGeminiChat(
            message = "Hãy dịch nội dung tiếng Trung sau sang tiếng Việt tự nhiên, đúng ngữ cảnh. " +
                "Chỉ trả về bản dịch, không giải thích, không thêm lời dẫn. Giữ nguyên tên riêng và con số.\n\n" +
                input,
            apiKey = geminiKey
        )
        require(result.isNotBlank()) { "Gemini không trả về bản dịch." }
        result.trim()
    }

    suspend fun synthesizeVietnamese(text: String, output: File) {
        require(text.isNotBlank()) { "Nội dung giọng đọc đang trống." }
        output.parentFile?.mkdirs()
        if (output.exists()) output.delete()

        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine<Unit> { continuation ->
                var engine: TextToSpeech? = null
                var finished = false
                fun finish(error: Throwable?) {
                    if (finished) return
                    finished = true
                    engine?.stop()
                    engine?.shutdown()
                    if (continuation.isActive) {
                        if (error == null) continuation.resume(Unit)
                        else continuation.resumeWith(Result.failure(error))
                    }
                }

                engine = TextToSpeech(context) { status ->
                    val tts = engine
                    if (status != TextToSpeech.SUCCESS || tts == null) {
                        finish(IllegalStateException("Không khởi tạo được bộ đọc văn bản Android."))
                        return@TextToSpeech
                    }

                    val languageStatus = tts.setLanguage(Locale("vi", "VN"))
                    if (languageStatus == TextToSpeech.LANG_MISSING_DATA ||
                        languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
                        finish(IllegalStateException("Điện thoại chưa có giọng đọc tiếng Việt. Hãy cài dữ liệu Text-to-Speech tiếng Việt trong cài đặt Android."))
                        return@TextToSpeech
                    }

                    val utteranceId = "muchi-${UUID.randomUUID()}"
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) = Unit
                        override fun onDone(id: String?) {
                            if (id == utteranceId) {
                                if (output.exists() && output.length() > 0L) finish(null)
                                else finish(IllegalStateException("Android TTS kết thúc nhưng không tạo được tệp âm thanh."))
                            }
                        }
                        override fun onError(id: String?) {
                            if (id == utteranceId) finish(IllegalStateException("Không tạo được giọng đọc tiếng Việt."))
                        }
                        override fun onError(id: String?, errorCode: Int) {
                            if (id == utteranceId) finish(IllegalStateException("TTS báo lỗi mã $errorCode."))
                        }
                    })

                    val params = Bundle()
                    val result = tts.synthesizeToFile(text, params, output, utteranceId)
                    if (result != TextToSpeech.SUCCESS) {
                        finish(IllegalStateException("Không thể bắt đầu tạo tệp giọng đọc (mã $result)."))
                    }
                }

                continuation.invokeOnCancellation {
                    engine?.stop()
                    engine?.shutdown()
                }
            }
        }
        require(output.exists() && output.length() > 0L) {
            "Không tìm thấy tệp giọng đọc sau khi tạo."
        }
    }

    suspend fun mergeVideoAndVoice(video: File, voice: File, output: File) =
        withContext(Dispatchers.IO) {
            require(video.exists() && video.length() > 0L) { "Không tìm thấy video đã tối ưu." }
            require(voice.exists() && voice.length() > 0L) { "Không tìm thấy âm thanh tiếng Việt." }
            output.parentFile?.mkdirs()
            if (output.exists()) output.delete()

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
                q(output)
            ).joinToString(" ")

            val session = FFmpegKit.execute(command)
            if (!ReturnCode.isSuccess(session.returnCode) ||
                !output.exists() || output.length() <= 0L) {
                output.delete()
                val detail = session.failStackTrace ?: session.allLogsAsString
                throw IllegalStateException("Ghép giọng Việt vào video thất bại: ${detail.take(500)}")
            }
        }
}
