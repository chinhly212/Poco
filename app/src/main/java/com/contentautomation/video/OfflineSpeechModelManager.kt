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
        val REQUIRED = listOf(WHISPER)
    }

    fun states(): List<ArtifactState> = REQUIRED.map { artifact ->
        val file = File(modelDir, artifact.fileName)
        val partial = File(modelDir, artifact.fileName + ".part")
        val valid = file.isFile && file.length() == artifact.expectedBytes &&
            runCatching { sha256(file) == artifact.sha256 }.getOrDefault(false)
        val stored = (if (file.exists()) file.length() else 0L) +
            (if (partial.exists()) partial.length() else 0L)
        ArtifactState(artifact, valid, stored)
    }

    suspend fun verifiedWhisperModel(): File? = withContext(Dispatchers.IO) {
        val model = File(modelDir, WHISPER.fileName)
        if (!model.isFile || model.length() != WHISPER.expectedBytes) return@withContext null
        if (!runCatching { sha256(model) == WHISPER.sha256 }.getOrDefault(false)) {
            return@withContext null
        }
        model
    }

    suspend fun downloadAll(onProgress: (String, Long, Long) -> Unit) = withContext(Dispatchers.IO) {
        modelDir.mkdirs()
        val pendingBytes = REQUIRED.filter { artifact ->
            val existing = File(modelDir, artifact.fileName)
            !(existing.isFile && existing.length() == artifact.expectedBytes &&
                runCatching { sha256(existing) == artifact.sha256 }.getOrDefault(false))
        }.sumOf { it.expectedBytes }
        val available = StatFs(modelDir.absolutePath).availableBytes
        require(available >= pendingBytes + 8L * 1024L * 1024L) {
            "Không đủ dung lượng trống cho các gói còn thiếu. Cần thêm khoảng ${(pendingBytes + 8L * 1024L * 1024L) / (1024L * 1024L)} MiB."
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
        if (part.isFile && part.length() == artifact.expectedBytes) {
            if (sha256(part) == artifact.sha256) {
                if (target.exists() && !target.delete()) {
                    throw IllegalStateException("Không thay thế được bản ${artifact.label} cũ.")
                }
                if (!part.renameTo(target)) {
                    throw IllegalStateException("Không thể hoàn tất cài đặt ${artifact.label}.")
                }
                onProgress(artifact.id, artifact.expectedBytes, artifact.expectedBytes)
                return
            }
            part.delete()
        }
        var lastError: Throwable? = null
        for (attempt in 1..3) {
            coroutineContext.ensureActive()
            var offset = if (part.isFile) part.length() else 0L
            if (offset > artifact.expectedBytes) {
                part.delete()
                offset = 0L
            }
            val requestBuilder = Request.Builder()
                .url(artifact.url)
                .header("Accept-Encoding", "identity")
            if (offset > 0L) requestBuilder.header("Range", "bytes=$offset-")
            try {
                client.newCall(requestBuilder.build()).execute().use { response ->
                    if (offset > 0L && response.code == 200) {
                        // The server ignored Range. Restart cleanly instead of appending a full file.
                        part.delete()
                        throw IllegalStateException("Máy chủ không hỗ trợ tiếp tục tải; LUNO sẽ tải lại từ đầu.")
                    }
                    if (offset > 0L) {
                        val expectedPrefix = "bytes $offset-"
                        require(response.code == 206 &&
                            response.header("Content-Range")?.startsWith(expectedPrefix) == true) {
                            "Máy chủ không trả đúng đoạn dữ liệu tiếp tục tải (HTTP ${response.code})."
                        }
                    } else {
                        require(response.isSuccessful) {
                            "Tải ${artifact.label} thất bại: HTTP ${response.code}."
                        }
                    }
                    val body = response.body ?: error("Máy chủ không trả dữ liệu ${artifact.label}.")
                    val expectedRemaining = artifact.expectedBytes - offset
                    val advertised = body.contentLength()
                    require(advertised < 0L || advertised == expectedRemaining) {
                        "Kích thước dữ liệu tải về của ${artifact.label} không khớp."
                    }
                    FileOutputStream(part, offset > 0L).use { output ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(256 * 1024)
                            var written = offset
                            while (true) {
                                coroutineContext.ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                                written += count
                                if (written > artifact.expectedBytes) {
                                    part.delete()
                                    throw IllegalStateException("Tệp ${artifact.label} lớn hơn kích thước mong đợi.")
                                }
                                onProgress(artifact.id, written, artifact.expectedBytes)
                            }
                        }
                        output.fd.sync()
                    }
                }
                if (!part.isFile || part.length() != artifact.expectedBytes) {
                    throw java.io.IOException("Tải ${artifact.label} chưa đủ dữ liệu; phần đã tải được giữ lại để tiếp tục.")
                }
                val actual = sha256(part)
                if (!actual.equals(artifact.sha256, ignoreCase = true)) {
                    part.delete()
                    throw IllegalStateException("SHA-256 của ${artifact.label} không khớp. Tệp không được cài đặt.")
                }
                if (target.exists() && !target.delete()) {
                    throw IllegalStateException("Không thay thế được bản ${artifact.label} cũ.")
                }
                if (!part.renameTo(target)) {
                    throw IllegalStateException("Không thể hoàn tất cài đặt ${artifact.label}.")
                }
                return
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                lastError = error
                if (error is IllegalStateException && error.message?.contains("không hỗ trợ tiếp tục tải") == true) {
                    // The next pass starts from byte zero after the partial file was removed.
                } else if (error !is java.io.IOException) {
                    throw error
                }
                if (attempt < 3) kotlinx.coroutines.delay(800L * attempt)
            }
        }
        throw IllegalStateException(
            lastError?.message ?: "Không thể tải ${artifact.label}. Phần dữ liệu đã tải có thể được tiếp tục ở lần sau.",
            lastError
        )
    }

    suspend fun removeAll() = withContext(Dispatchers.IO) {
        REQUIRED.forEach { artifact ->
            val complete = File(modelDir, artifact.fileName)
            val partial = File(modelDir, artifact.fileName + ".part")
            check(!complete.exists() || complete.delete()) { "Không xóa được ${artifact.label}." }
            check(!partial.exists() || partial.delete()) { "Không xóa được dữ liệu tải dở của ${artifact.label}." }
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
