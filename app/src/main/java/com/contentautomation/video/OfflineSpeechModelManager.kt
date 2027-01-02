package com.contentautomation.video

import android.content.Context
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/**
 * Downloads the pinned, multilingual Whisper model and Silero VAD artifact.
 * A model is reported installed only after exact byte-count and SHA-256 checks.
 *
 * NOTE: this manages verified model artifacts. Native whisper.cpp inference is a
 * separate integration and must not be inferred from the presence of these files.
 */
class OfflineSpeechModelManager(context: Context) {
    private val modelDir = File(context.filesDir, "luno-models")
    private val client = OkHttpClient.Builder()
        .callTimeout(java.time.Duration.ofMinutes(20))
        .build()

    data class Artifact(
        val id: String,
        val label: String,
        val fileName: String,
        val url: String,
        val expectedBytes: Long,
        val sha256: String
    )

    data class ArtifactState(
        val artifact: Artifact,
        val installed: Boolean,
        val storedBytes: Long
    )

    companion object {
        private const val MODEL_REVISION = "c521a4b02f422512d734391fdf08bb08c0862f68"
        val WHISPER = Artifact(
            id = "whisper-tiny-multilingual",
            label = "Whisper Tiny đa ngôn ngữ",
            fileName = "ggml-tiny-q5_1.bin",
            url = "https://huggingface.co/ggerganov/whisper.cpp/resolve/$MODEL_REVISION/ggml-tiny-q5_1.bin",
            expectedBytes = 32_152_673L,
            sha256 = "818710568da3ca15689e31a743197b520007872ff9576237bda97bd1b469c3d7"
        )
        val VAD = Artifact(
            id = "silero-vad",
            label = "Silero VAD",
            fileName = "ggml-silero-v6.2.0.bin",
            url = "https://huggingface.co/ggml-org/whisper-vad/resolve/9ffd54a1e1ee413ddf265af9913beaf518d1639b/ggml-silero-v6.2.0.bin",
            expectedBytes = 885_098L,
            sha256 = "2aa269b785eeb53a82983a20501ddf7c1d9c48e33ab63a41391ac6c9f7fb6987"
        )
        val REQUIRED = listOf(WHISPER, VAD)
    }

    fun states(): List<ArtifactState> = REQUIRED.map { artifact ->
        val file = File(modelDir, artifact.fileName)
        val valid = file.isFile && file.length() == artifact.expectedBytes &&
            runCatching { sha256(file) == artifact.sha256 }.getOrDefault(false)
        ArtifactState(artifact, valid, if (file.exists()) file.length() else 0L)
    }

    suspend fun downloadAll(onProgress: (String, Long, Long) -> Unit) = withContext(Dispatchers.IO) {
        modelDir.mkdirs()
        val totalRequired = REQUIRED.sumOf { it.expectedBytes }
        val available = StatFs(modelDir.absolutePath).availableBytes
        require(available >= totalRequired + 8L * 1024L * 1024L) {
            "Không đủ dung lượng trống. Cần khoảng 42 MB trống để tải và xác minh gói."
        }
        REQUIRED.forEach { artifact ->
            coroutineContext.ensureActive()
            val target = File(modelDir, artifact.fileName)
            if (target.isFile && target.length() == artifact.expectedBytes &&
                runCatching { sha256(target) == artifact.sha256 }.getOrDefault(false)) {
                onProgress(artifact.id, artifact.expectedBytes, artifact.expectedBytes)
            } else {
                downloadOne(artifact, target, onProgress)
            }
        }
    }

    private suspend fun downloadOne(
        artifact: Artifact,
        target: File,
        onProgress: (String, Long, Long) -> Unit
    ) {
        val part = File(modelDir, artifact.fileName + ".part")
        if (part.exists()) part.delete()
        val request = Request.Builder().url(artifact.url).header("Accept-Encoding", "identity").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("Tải ${artifact.label} thất bại: HTTP ${response.code}.")
            val body = response.body ?: throw IllegalStateException("Máy chủ không trả dữ liệu ${artifact.label}.")
            val advertised = body.contentLength()
            if (advertised >= 0 && advertised != artifact.expectedBytes) {
                throw IllegalStateException("Kích thước ${artifact.label} từ máy chủ không khớp bản đã ghim.")
            }
            body.byteStream().use { input ->
                FileOutputStream(part).use { output ->
                    val buffer = ByteArray(256 * 1024)
                    var count: Int
                    var written = 0L
                    while (input.read(buffer).also { count = it } != -1) {
                        coroutineContext.ensureActive()
                        output.write(buffer, 0, count)
                        written += count
                        if (written > artifact.expectedBytes) {
                            throw IllegalStateException("Tệp ${artifact.label} lớn hơn kích thước mong đợi.")
                        }
                        onProgress(artifact.id, written, artifact.expectedBytes)
                    }
                    output.fd.sync()
                }
            }
        }
        if (!part.isFile || part.length() != artifact.expectedBytes) {
            part.delete()
            throw IllegalStateException("Tải ${artifact.label} chưa đủ dữ liệu; hãy thử lại.")
        }
        val actual = sha256(part)
        if (!actual.equals(artifact.sha256, ignoreCase = true)) {
            part.delete()
            throw IllegalStateException("SHA-256 của ${artifact.label} không khớp. Tệp không được cài đặt.")
        }
        if (target.exists() && !target.delete()) {
            part.delete()
            throw IllegalStateException("Không thay thế được bản ${artifact.label} cũ.")
        }
        if (!part.renameTo(target)) {
            part.delete()
            throw IllegalStateException("Không thể hoàn tất cài đặt ${artifact.label}.")
        }
    }

    suspend fun removeAll() = withContext(Dispatchers.IO) {
        REQUIRED.forEach { artifact ->
            File(modelDir, artifact.fileName).delete()
            File(modelDir, artifact.fileName + ".part").delete()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(256 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
