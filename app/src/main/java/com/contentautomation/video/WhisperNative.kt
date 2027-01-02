package com.contentautomation.video

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * JNI entry point for the CPU-only whisper.cpp runtime.
 * Input audio must be mono, 16 kHz, little-endian float32 PCM.
 */
internal object WhisperNative {
    init {
        System.loadLibrary("LunoWhisper")
    }

    private external fun transcribeNative(
        modelPath: String,
        audioPath: String,
        threadCount: Int
    ): String

    suspend fun transcribe(model: File, audio: File): String = withContext(Dispatchers.IO) {
        require(model.isFile && model.length() > 0L) { "Không tìm thấy model Whisper đã cài." }
        require(audio.isFile && audio.length() >= 4L) { "Không tìm thấy dữ liệu PCM để nhận diện." }
        val threads = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 4)
        transcribeNative(model.absolutePath, audio.absolutePath, threads).trim()
            .also { require(it.isNotBlank()) { "Whisper không trả về nội dung nhận diện." } }
    }
}
