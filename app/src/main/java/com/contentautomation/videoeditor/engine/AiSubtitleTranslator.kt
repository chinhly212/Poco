package com.contentautomation.videoeditor.engine

import com.contentautomation.videoeditor.domain.SubtitleCue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Dual-model subtitle translation with validated output and bounded retries.
 * Primary: Gemini 3.8 Flash. Fallback: Gemini 3.5 Flash-Lite.
 */
class AiSubtitleTranslator {
    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()

    private val models = listOf("gemini-3.8-flash", "gemini-3.5-flash-lite")

    suspend fun translate(
        cues: List<SubtitleCue>,
        sourceLanguage: String,
        targetLanguage: String,
        geminiApiKey: String,
        onProgress: suspend (String) -> Unit = {}
    ): List<SubtitleCue> = withContext(Dispatchers.IO) {
        require(cues.isNotEmpty()) { "Chưa có phụ đề để dịch." }
        require(geminiApiKey.isNotBlank()) { "Chưa lưu API Gemini. Vào Cài đặt > API để nhập khóa Gemini." }

        val translated = linkedMapOf<Long, String>()
        val orderedCues = cues.sortedBy { it.startMs }

        orderedCues.chunked(12).forEachIndexed { batchIndex, batch ->
            onProgress("Đang chuẩn bị nhóm phụ đề ${batchIndex + 1}/${(orderedCues.size + 11) / 12}...")
            val contextStart = batchIndex * 12
            val previousContext = orderedCues
                .subList((contextStart - 3).coerceAtLeast(0), contextStart)
                .joinToString("\n") { it.sourceText }
            val nextStart = (contextStart + batch.size).coerceAtMost(orderedCues.size)
            val nextContext = orderedCues
                .subList(nextStart, (nextStart + 3).coerceAtMost(orderedCues.size))
                .joinToString("\n") { it.sourceText }

            val items = JSONArray()
            batch.forEach { items.put(JSONObject().put("id", it.id).put("text", it.sourceText)) }
            val prompt = "Bạn là biên dịch viên phụ đề chuyên nghiệp. Dịch từ $sourceLanguage sang $targetLanguage. " +
                "Dùng ngữ cảnh trước/sau để hiểu mạch hội thoại, đại từ, tên riêng và sắc thái; không dịch lại phần ngữ cảnh. " +
                "Giữ nguyên ID, số lượng dòng, ý nghĩa và cách xưng hô nhất quán. Mỗi dòng ngắn gọn, tự nhiên, phù hợp lời thoại. " +
                "Không thêm giải thích, không gộp hoặc bỏ dòng. Chỉ trả JSON hợp lệ dạng {translations:[{id,text}]}. " +
                "Ngữ cảnh trước: $previousContext. Ngữ cảnh sau: $nextContext. Các dòng cần dịch: $items"

            val body = JSONObject()
                .put("contents", JSONArray().put(JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
                .put("generationConfig", JSONObject()
                    .put("temperature", 0.2)
                    .put("responseMimeType", "application/json"))

            var batchTranslation: Map<Long, String>? = null
            val failures = mutableListOf<String>()

            for ((modelIndex, model) in models.withIndex()) {
                var modelSucceeded = false
                onProgress("Đang dịch nhóm ${batchIndex + 1}: mô hình ${modelIndex + 1}/${models.size}...")
                for (attempt in 0..2) {
                    try {
                        val request = Request.Builder()
                            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
                            .header("x-goog-api-key", geminiApiKey)
                            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                            .build()

                        val responseText = http.newCall(request).execute().use { response ->
                            val raw = response.body?.string().orEmpty()
                            if (!response.isSuccessful) {
                                val message = runCatching {
                                    JSONObject(raw).optJSONObject("error")?.optString("message")
                                }.getOrNull()
                                throw TranslationHttpException(
                                    response.code,
                                    "Gemini $model HTTP ${response.code}: ${message ?: raw.take(220)}"
                                )
                            }
                            JSONObject(raw).optJSONArray("candidates")
                                ?.optJSONObject(0)?.optJSONObject("content")
                                ?.optJSONArray("parts")?.optJSONObject(0)?.optString("text")
                                ?.takeIf { it.isNotBlank() }
                                ?: throw IOException("Gemini $model không trả nội dung ở nhóm ${batchIndex + 1}.")
                        }

                        val clean = responseText.trim()
                            .removePrefix("```json").removePrefix("```")
                            .removeSuffix("```").trim()
                        val list = runCatching { JSONObject(clean).optJSONArray("translations") }.getOrNull()
                            ?: throw IOException("Gemini $model trả JSON không hợp lệ ở nhóm ${batchIndex + 1}.")

                        val expectedIds = batch.map { it.id }.toSet()
                        val received = linkedMapOf<Long, String>()
                        for (i in 0 until list.length()) {
                            val row = list.optJSONObject(i)
                                ?: throw IOException("Gemini trả phần tử không hợp lệ ở nhóm ${batchIndex + 1}.")
                            val id = row.optLong("id", Long.MIN_VALUE)
                            val text = row.optString("text").trim()
                            if (id == Long.MIN_VALUE || id !in expectedIds || text.isBlank() || received.containsKey(id)) {
                                throw IOException("Gemini trả ID hoặc nội dung không hợp lệ ở nhóm ${batchIndex + 1}.")
                            }
                            received[id] = text
                        }
                        if (received.keys != expectedIds) {
                            throw IOException("Gemini dịch thiếu dòng ở nhóm ${batchIndex + 1}.")
                        }
                        batchTranslation = received
                        modelSucceeded = true
                        break
                    } catch (error: Exception) {
                        failures += error.message ?: error.javaClass.simpleName
                        val retryable = error !is TranslationHttpException ||
                            error.statusCode == 408 || error.statusCode == 429 || error.statusCode in 500..599
                        if (retryable && attempt < 2) {
                            val waitSeconds = if (attempt == 0) 5 else 10
                            onProgress("Mô hình tạm lỗi. Thử lại sau ${waitSeconds} giây...")
                            delay(waitSeconds * 1_000L)
                        } else {
                            break
                        }
                    }
                }
                if (modelSucceeded) break
            }

            val result = batchTranslation ?: throw IOException(
                "Cả hai mô hình dịch đều thất bại ở nhóm ${batchIndex + 1}. " +
                    failures.takeLast(4).joinToString(" | ")
            )
            translated.putAll(result)
            onProgress("Đã dịch ${translated.size}/${orderedCues.size} đoạn phụ đề.")
        }

        cues.map { cue ->
            cue.copy(translatedText = translated[cue.id] ?: throw IOException("Thiếu bản dịch #${cue.id}."))
        }
    }

    private class TranslationHttpException(
        val statusCode: Int,
        message: String
    ) : IOException(message)
}
