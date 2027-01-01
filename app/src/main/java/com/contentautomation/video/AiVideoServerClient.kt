package com.contentautomation.video

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.TimeUnit

data class AiVideoDownloadResult(
    val provider: String,
    val title: String?,
    val bytesWritten: Long
)

data class AiVideoFormat(
    val label: String,
    val type: String,
    val extension: String,
    val fileSize: Long?,
    val url: String
)

data class AiVideoResolvedResult(
    val videoUrl: String,
    val provider: String,
    val title: String?,
    val thumbnail: String? = null,
    val formats: List<AiVideoFormat> = emptyList()
)

data class AiServerHealth(
    val version: String,
    val aiReady: Boolean,
    val configuredProviders: List<String>
)

data class AiChatTurn(val role: String, val content: String)

data class AiVideoChatResult(
    val type: String,
    val message: String,
    val videoUrl: String? = null,
    val provider: String? = null,
    val title: String? = null,
    val providerErrors: List<String> = emptyList()
)

/**
 * Calls the user's AI Video Server. Provider failover (GenDownload and its
 * fallbacks) is performed by the server; this client only streams the
 * resulting temporary video URL to the device.
 */
class AiVideoServerClient(
    private val baseUrl: String = DEFAULT_BASE_URL
) {
    /**
     * Executes an OkHttp request on IO and keeps cancellation connected to both
     * the socket and the worker. The suspend parser allows streamed downloads to
     * report progress without blocking cancellation.
     */
    private suspend fun <T> executeCancellable(
        request: Request,
        parse: suspend (okhttp3.Response) -> T
    ): T = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(request)
        val worker = CoroutineScope(continuation.context).launch(Dispatchers.IO) {
            try {
                val result = call.execute().use { response -> parse(response) }
                if (continuation.isActive) {
                    continuation.resumeWith(Result.success(result))
                }
            } catch (error: Exception) {
                if (continuation.isActive) {
                    continuation.resumeWith(Result.failure(error))
                }
            }
        }
        continuation.invokeOnCancellation {
            call.cancel()
            worker.cancel()
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.MINUTES)
        .writeTimeout(60, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.MINUTES)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .build()

    suspend fun getHealth(): AiServerHealth = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("${baseUrl.trimEnd('/')}/health").get().build()
        executeCancellable(request) { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("Health HTTP ${response.code}: ${body.take(200)}")
            val json = JSONObject(body)
            if (json.optString("status") != "healthy") throw IOException("Máy chủ chưa sẵn sàng.")
            val providersJson = json.optJSONArray("ai_providers")
            val providers = buildList {
                if (providersJson != null) {
                    for (index in 0 until providersJson.length()) add(providersJson.optString(index))
                } else {
                    if (json.optBoolean("gemini_configured")) add("Gemini")
                    if (json.optBoolean("openrouter_configured")) add("OpenRouter")
                    if (json.optBoolean("deepseek_configured")) add("DeepSeek")
                }
            }
            AiServerHealth(
                version = json.optString("version", "unknown"),
                aiReady = json.optBoolean("ai_ready", providers.isNotEmpty()),
                configuredProviders = providers
            )
        }
    }

    suspend fun checkHealth(): String {
        val health = getHealth()
        return if (health.aiReady) {
            "Máy chủ hoạt động · AI: ${health.configuredProviders.joinToString()}"
        } else {
            "Máy chủ hoạt động nhưng chưa cấu hình API mô hình AI."
        }
    }

    /**
     * Sends text chat directly to Google's Gemini Interactions API.
     * This avoids depending on the separate Render server for ordinary AI chat.
     */
    suspend fun sendGeminiChat(
        message: String,
        apiKey: String,
        history: List<AiChatTurn> = emptyList()
    ): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Chưa lưu Gemini API key." }
        require(message.isNotBlank()) { "Nội dung tin nhắn đang trống." }

        val transcript = buildString {
            append(
                "Bạn là trợ lý AI tích hợp trong ứng dụng LUNO. Tên ứng dụng hiện tại và duy nhất là LUNO; " +
                    "không được gọi ứng dụng bằng tên cũ MuChi hoặc tên nào khác. " +
                    "Luôn trả lời bằng văn bản thuần túy, không dùng Markdown, không dùng dấu sao để in đậm/in nghiêng, " +
                    "không dùng dấu thăng làm tiêu đề, không dùng dấu backtick, không dùng bảng hoặc ký hiệu định dạng. " +
                    "Dùng câu văn và xuống dòng thông thường, giữ nội dung rõ ràng, dễ đọc.\\n\\n"
            )
            history.takeLast(12).forEach { turn ->
                if (turn.content.isNotBlank() && turn.role in setOf("user", "assistant")) {
                    append(if (turn.role == "user") "Người dùng" else "Trợ lý")
                    append(": ")
                    append(turn.content.take(2000))
                    append(" | ")
                }
            }
            append("Người dùng: ")
            append(message.take(6000))
        }

        val payload = JSONObject()
            .put("model", "gemini-helium")
            .put("input", transcript)
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/interactions")
            .header("x-goog-api-key", apiKey)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        executeCancellable(request) { response ->
            val body = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()
            if (!response.isSuccessful) {
                val error = json?.optJSONObject("error")
                val detail = error?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: json?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: body.take(300).ifBlank { "HTTP ${response.code}" }
                throw IOException("Gemini HTTP ${response.code}: ${detail.take(350)}")
            }
            val result = json ?: throw IOException("Gemini trả về dữ liệu JSON không hợp lệ.")
            val directText = result.optString("output_text").takeIf { it.isNotBlank() }
            val stepText = result.optJSONArray("steps")?.let { steps ->
                buildList {
                    for (index in 0 until steps.length()) {
                        val step = steps.optJSONObject(index) ?: continue
                        if (step.optString("type") != "model_output") continue
                        val content = step.optJSONArray("content") ?: continue
                        for (partIndex in 0 until content.length()) {
                            val part = content.optJSONObject(partIndex) ?: continue
                            part.optString("text").takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }.joinToString(" | ")
            }.orEmpty()
            (directText ?: stepText).orEmpty().trim().ifBlank {
                throw IOException("Gemini đã nhận yêu cầu nhưng không trả về nội dung văn bản.")
            }
        }
    }

    suspend fun validateProvider(provider: String, apiKey: String): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "API key không được để trống." }
        if (provider.equals("gemini", ignoreCase = true)) {
            sendGeminiChat("Chỉ trả lời OK.", apiKey)
            return@withContext "Gemini API hoạt động và đã tạo được phản hồi."
        }
        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/validate")
            .post(JSONObject().put("provider", provider.lowercase()).toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("X-Provider-Api-Key", apiKey)
            .build()
        executeCancellable(request) { response ->
            val body = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()
            if (!response.isSuccessful || json?.optBoolean("valid") != true) {
                throw IOException((json?.optString("message")?.takeIf { it.isNotBlank() } ?: json?.optString("detail")?.takeIf { it.isNotBlank() })
                    ?: "Kiểm tra API thất bại: HTTP ${response.code}")
            }
            json.optString("message", "Kết nối thành công")
        }
    }

    suspend fun transcribeAudio(audio: File, geminiApiKey: String): String = withContext(Dispatchers.IO) {
        require(audio.exists() && audio.length() > 0L) { "Tệp âm thanh đang trống." }
        require(geminiApiKey.isNotBlank()) { "Chưa có Gemini API key để nhận diện lời nói." }
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "file",
                audio.name,
                audio.asRequestBody("audio/mp4".toMediaType())
            )
            .build()
        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/transcribe")
            .header("X-Gemini-Api-Key", geminiApiKey)
            .post(requestBody)
            .build()
        executeCancellable(request) { response ->
            val body = response.body?.string().orEmpty()
            val payload = runCatching { JSONObject(body) }.getOrNull()
            if (!response.isSuccessful || payload?.optString("status") != "success") {
                val detail = payload?.optString("detail")?.takeIf { it.isNotBlank() }
                    ?: "HTTP ${response.code}"
                throw IOException("Nhận diện âm thanh thất bại: ${detail.take(240)}")
            }
            payload.optString("transcript").trim().also {
                if (it.isBlank()) throw IOException("Máy chủ không trả về nội dung nhận diện.")
            }
        }
    }

    suspend fun sendChat(
        message: String,
        apiKeys: Map<String, String> = emptyMap(),
        history: List<AiChatTurn> = emptyList()
    ): AiVideoChatResult = withContext(Dispatchers.IO) {
        val historyJson = JSONArray()
        history.takeLast(12).forEach { turn ->
            if (turn.role in setOf("user", "assistant") && turn.content.isNotBlank()) {
                historyJson.put(
                    JSONObject()
                        .put("role", turn.role)
                        .put("content", turn.content.take(2000))
                )
            }
        }
        val json = JSONObject()
            .put("message", message)
            .put("history", historyJson)
        val builder = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/chat")
            .post(json.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        apiKeys["gemini"]?.takeIf { it.isNotBlank() }?.let { builder.header("X-Gemini-Api-Key", it) }
        apiKeys["openrouter"]?.takeIf { it.isNotBlank() }?.let { builder.header("X-OpenRouter-Api-Key", it) }
        apiKeys["deepseek"]?.takeIf { it.isNotBlank() }?.let { builder.header("X-DeepSeek-Api-Key", it) }
        val request = builder.build()
        executeCancellable(request) { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("AI HTTP ${response.code}: ${body.take(300)}")
            val payload = JSONObject(body)
            val data = payload.optJSONObject("data")
            AiVideoChatResult(
                type = payload.optString("type", "text"),
                message = payload.optString("message", "Máy chủ không trả lời."),
                videoUrl = data?.optString("video_url")?.takeIf { it.isNotBlank() },
                provider = data?.optString("provider")?.takeIf { it.isNotBlank() },
                title = data?.optString("title")?.takeIf { it.isNotBlank() },
                providerErrors = (payload.optJSONArray("errors")
                    ?: payload.optJSONArray("provider_errors"))?.let { errors ->
                    buildList {
                        for (index in 0 until errors.length()) {
                            errors.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }.orEmpty()
            )
        }
    }

    /**
     * Uses GenDownload's documented REST API:
     * POST https://gendownload.com/api/extract
     */
    suspend fun resolveVideo(sourceUrl: String): AiVideoResolvedResult = withContext(Dispatchers.IO) {
        val normalizedUrl = sourceUrl.trim()
        require(normalizedUrl.startsWith("https://") || normalizedUrl.startsWith("http://")) {
            "Liên kết video không hợp lệ."
        }
        val request = Request.Builder()
            .url("https://gendownload.com/api/extract")
            .post(JSONObject().put("url", normalizedUrl).toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json")
            .build()

        executeCancellable(request) { response ->
            val body = response.body?.string().orEmpty()
            val payload = runCatching { JSONObject(body) }.getOrNull()
            if (!response.isSuccessful) {
                val detail = payload?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: payload?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: "HTTP ${response.code}"
                throw IOException("GenDownload không phân tích được liên kết: ${detail.take(300)}")
            }
            val json = payload ?: throw IOException("GenDownload trả dữ liệu JSON không hợp lệ.")
            val formatsJson = json.optJSONArray("formats")
                ?: throw IOException("GenDownload không trả danh sách định dạng tải xuống.")
            val formats = buildList {
                for (index in 0 until formatsJson.length()) {
                    val item = formatsJson.optJSONObject(index) ?: continue
                    val url = item.optString("url")
                    val type = item.optString("type", "video")
                    if (type != "video" || !url.startsWith("https://")) continue
                    add(
                        AiVideoFormat(
                            label = item.optString("label").ifBlank { "Chất lượng ${index + 1}" },
                            type = type,
                            extension = item.optString("ext", "mp4"),
                            fileSize = item.optLong("filesize").takeIf { it > 0L },
                            url = url
                        )
                    )
                }
            }
            if (formats.isEmpty()) throw IOException("Không tìm thấy định dạng video có thể tải.")
            AiVideoResolvedResult(
                videoUrl = formats.first().url,
                provider = json.optString("source").ifBlank { "GenDownload" },
                title = json.optString("title").takeIf { it.isNotBlank() },
                thumbnail = json.optString("thumbnail").takeIf { it.startsWith("https://") },
                formats = formats
            )
        }
    }

    /**
     * Streams the selected GenDownload /api/stream URL directly to MediaStore.
     * The API returns tokenized streaming URLs; no intermediate proxy is used.
     */
    suspend fun downloadResolvedVideoToGallery(
        videoUrl: String,
        saver: MediaStoreSaver,
        displayName: String,
        provider: String?,
        title: String?,
        sourceUrl: String
    ): AiVideoDownloadResult = withContext(Dispatchers.IO) {
        require(videoUrl.startsWith("https://")) { "Đường dẫn tải video không hợp lệ." }
        val request = Request.Builder()
            .url(videoUrl)
            .get()
            .header("Accept", "video/*,audio/*,application/octet-stream")
            .build()

        executeCancellable(request) { response ->
            if (!response.isSuccessful) {
                val bodyText = response.body?.string().orEmpty()
                val detail = runCatching {
                    JSONObject(bodyText).optString("error").ifBlank {
                        JSONObject(bodyText).optString("message")
                    }
                }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: bodyText.take(240).ifBlank { "HTTP ${response.code}" }
                throw IOException("GenDownload tải video thất bại: ${detail.take(240)}")
            }
            val body = response.body ?: throw IOException("GenDownload trả dữ liệu rỗng.")
            val type = body.contentType()?.toString()?.lowercase().orEmpty()
            if (type.contains("text/html") || type.contains("application/json")) {
                throw IOException("GenDownload không trả về tệp media hợp lệ.")
            }
            val expectedBytes = body.contentLength().takeIf { it > 0L }
            var bytesWritten = 0L
            saver.saveVideoFromStream(
                body.byteStream(),
                displayName,
                expectedBytes
            ) { copied -> bytesWritten = copied }
            if (bytesWritten <= 0L) throw IOException("Tệp tải xuống bị rỗng.")
            AiVideoDownloadResult(
                provider = provider ?: "GenDownload",
                title = title,
                bytesWritten = bytesWritten
            )
        }
    }

    suspend fun downloadVideo(
        sourceUrl: String,
        destination: File,
        onProgress: suspend (downloadedBytes: Long, totalBytes: Long?) -> Unit = { _, _ -> }
    ): AiVideoDownloadResult = withContext(Dispatchers.IO) {
        val parent = destination.absoluteFile.parentFile
            ?: throw IOException("Không xác định được thư mục lưu video.")
        if (!parent.isDirectory && !parent.mkdirs()) {
            throw IOException("Không thể tạo thư mục lưu video.")
        }
        val temporary = File(
            parent,
            destination.name + ".part-" + java.util.UUID.randomUUID()
        )
        val resolveRequest = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/download")
            .post(JSONObject().put("url", sourceUrl).toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json")
            .build()

        try {
            val payload = executeCancellable(resolveRequest) { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorPayload = runCatching { JSONObject(body) }.getOrNull()
                    val message = errorPayload?.optString("message")
                        ?.takeIf { it.isNotBlank() }
                        ?: errorPayload?.optString("detail")?.takeIf { it.isNotBlank() }
                    val providerErrors = (errorPayload?.optJSONArray("provider_errors")
                        ?: errorPayload?.optJSONArray("errors"))?.let { errors ->
                        buildList {
                            for (index in 0 until errors.length()) {
                                errors.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                    }.orEmpty()
                    val detail = buildList {
                        message?.let(::add)
                        addAll(providerErrors)
                    }.joinToString(" | ").ifBlank { body.take(500) }
                    throw IOException("Máy chủ không tìm được video: $detail")
                }
                JSONObject(body)
            }

            if (payload.optString("status") != "success") {
                throw IOException(payload.optString("message", "Máy chủ không tìm được video."))
            }
            val videoUrl = payload.optString("video_url")
            if (!videoUrl.startsWith("https://") && !videoUrl.startsWith("http://")) {
                throw IOException("Máy chủ không trả về đường dẫn video hợp lệ.")
            }

            val proxyPayload = JSONObject()
                .put("video_url", videoUrl)
                .put("source_url", sourceUrl)
                .put("provider", payload.optString("provider", ""))
            val proxyRequest = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/download/proxy")
                .post(proxyPayload.toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Accept", "video/*,application/octet-stream")
                .build()

            val bytes = executeCancellable(proxyRequest) { response ->
                if (!response.isSuccessful) {
                    val bodyText = response.body?.string().orEmpty()
                    val detail = runCatching { JSONObject(bodyText).optString("detail") }
                        .getOrNull()?.takeIf { it.isNotBlank() }
                        ?: bodyText.take(400).ifBlank { "HTTP ${response.code}" }
                    throw IOException("Không thể nhận video qua máy chủ: $detail")
                }
                val body = response.body ?: throw IOException("Máy chủ trả dữ liệu video rỗng.")
                val contentType = body.contentType()?.toString()?.lowercase().orEmpty()
                if (contentType.contains("text/html") || contentType.contains("application/json")) {
                    throw IOException("Máy chủ không trả dữ liệu video ($contentType).")
                }
                val expectedBytes = body.contentLength().takeIf { it > 0L }
                var copied = 0L
                var lastReported = 0L
                temporary.outputStream().buffered().use { output ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            kotlinx.coroutines.currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            copied += count
                            if (copied - lastReported >= 256 * 1024 ||
                                (expectedBytes != null && copied >= expectedBytes)) {
                                output.flush()
                                onProgress(copied, expectedBytes)
                                lastReported = copied
                            }
                        }
                        output.flush()
                    }
                }
                if (copied > lastReported) onProgress(copied, expectedBytes)
                if (copied <= 0L) throw IOException("Video tải về bị rỗng.")
                if (expectedBytes != null && copied != expectedBytes) {
                    throw IOException("Video chưa tải đủ dữ liệu: $copied/$expectedBytes byte.")
                }
                copied
            }

            if (!temporary.isFile || temporary.length() != bytes || bytes <= 0L) {
                throw IOException("Không xác minh được file video sau khi tải.")
            }
            try {
                Files.move(
                    temporary.toPath(),
                    destination.canonicalFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: Exception) {
                Files.move(
                    temporary.toPath(),
                    destination.canonicalFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
            }
            AiVideoDownloadResult(
                provider = payload.optString("provider", "MuChi"),
                title = payload.optString("title").takeIf { it.isNotBlank() },
                bytesWritten = bytes
            )
        } catch (error: Exception) {
            temporary.delete()
            if (error is CancellationException) throw error
            if (error is IOException) throw error
            throw IOException(
                "Không thể tải video qua máy chủ: ${error.message ?: error.javaClass.simpleName}",
                error
            )
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://ai-video-server-59tj.onrender.com"
    }
}
