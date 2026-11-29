package com.contentautomation.videoeditor.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads the official Apache-2.0 PP-OCRv5 Mobile Chinese model files on first use.
 * Model files stay in app-private storage and are not bundled into the APK.
 */
class PaddleOcrModelManager(context: Context) {
    data class ModelFiles(
        val detection: File,
        val recognition: File,
        val recognitionConfig: File
    )

    private val modelDirectory = File(context.applicationContext.filesDir, "models/ppocrv5-mobile-zh")

    suspend fun ensureModels(
        onProgress: ((fileName: String, downloadedBytes: Long, totalBytes: Long) -> Unit)? = null
    ): ModelFiles = withContext(Dispatchers.IO) {
        if (!modelDirectory.exists() && !modelDirectory.mkdirs()) {
            throw IllegalStateException("Không thể tạo thư mục lưu mô hình OCR.")
        }

        val detection = downloadIfMissing(
            "det/inference.onnx",
            "https://huggingface.co/PaddlePaddle/PP-OCRv5_mobile_det_onnx/resolve/main/inference.onnx?download=true",
            1_000_000L,
            onProgress
        )
        val recognition = downloadIfMissing(
            "rec/inference.onnx",
            "https://huggingface.co/PaddlePaddle/PP-OCRv5_mobile_rec_onnx/resolve/main/inference.onnx?download=true",
            5_000_000L,
            onProgress
        )
        val config = downloadIfMissing(
            "rec/inference.yml",
            "https://huggingface.co/PaddlePaddle/PP-OCRv5_mobile_rec_onnx/resolve/main/inference.yml?download=true",
            10_000L,
            onProgress
        )
        ModelFiles(detection, recognition, config)
    }

    private fun downloadIfMissing(
        relativePath: String,
        url: String,
        minimumBytes: Long,
        onProgress: ((String, Long, Long) -> Unit)?
    ): File {
        val target = File(modelDirectory, relativePath)
        if (target.isFile && target.length() >= minimumBytes) return target
        target.parentFile?.let { if (!it.exists() && !it.mkdirs()) {
            throw IllegalStateException("Không thể tạo thư mục mô hình OCR.")
        } }

        val temporary = File(target.parentFile, target.name + ".download")
        if (temporary.exists()) temporary.delete()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "MUCHI-Android/1.0")
        }

        return try {
            connection.connect()
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IllegalStateException("Tải mô hình OCR thất bại (HTTP $status).")
            }
            val total = connection.contentLengthLong.coerceAtLeast(-1L)
            var downloaded = 0L
            connection.inputStream.use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        onProgress?.invoke(target.name, downloaded, total)
                    }
                    output.flush()
                }
            }
            if (downloaded < minimumBytes) {
                throw IllegalStateException("Tệp mô hình OCR không đầy đủ: ${target.name}.")
            }
            if (target.exists() && !target.delete()) {
                throw IllegalStateException("Không thể thay thế tệp mô hình OCR cũ.")
            }
            if (!temporary.renameTo(target)) {
                throw IllegalStateException("Không thể hoàn tất lưu mô hình OCR.")
            }
            target
        } catch (error: Throwable) {
            temporary.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }
}
