package com.contentautomation.videoeditor.engine

import com.contentautomation.videoeditor.domain.SubtitleCue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Translate subtitles directly with the Gemini API key saved in MuChi Settings. */
class AiSubtitleTranslator {
    private val http = OkHttpClient.Builder().connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS).callTimeout(150, TimeUnit.SECONDS).build()

    suspend fun translate(cues: List<SubtitleCue>, sourceLanguage: String, targetLanguage: String, geminiApiKey: String): List<SubtitleCue> = withContext(Dispatchers.IO) {
        require(cues.isNotEmpty()) { "Chưa có phụ đề để dịch." }
        require(geminiApiKey.isNotBlank()) { "Chưa lưu API Gemini. Vào Cài đặt > API để nhập khóa Gemini." }
        val translated = linkedMapOf<Long, String>()
        val orderedCues = cues.sortedBy { it.startMs }
        orderedCues.chunked(12).forEachIndexed { batchIndex, batch ->
            val items = JSONArray()
            batch.forEach { items.put(JSONObject().put("id", it.id).put("text", it.sourceText)) }
            // Context is supplied as reference only; neighboring lines are not re-translated.
            val contextStart = (batchIndex * 12)
            val previousContext = orderedCues
                .subList((contextStart - 3).coerceAtLeast(0), contextStart)
                .joinToString("\n") { it.sourceText }
            val nextStart = (contextStart + batch.size).coerceAtMost(orderedCues.size)
            val nextContext = orderedCues
                .subList(nextStart, (nextStart + 3).coerceAtMost(orderedCues.size))
                .joinToString("\n") { it.sourceText }
            val prompt = "Bạn là biên dịch viên phụ đề chuyên nghiệp. Dịch từ $sourceLanguage sang $targetLanguage. " +
                "Dùng ngữ cảnh trước/sau để hiểu mạch hội thoại, đại từ, tên riêng và sắc thái; không dịch lại phần ngữ cảnh. " +
                "Giữ nguyên ID, số lượng dòng, ý nghĩa và cách xưng hô nhất quán. Mỗi dòng ngắn gọn, tự nhiên, phù hợp lời thoại. " +
                "Không thêm giải thích, không gộp hoặc bỏ dòng. Chỉ trả JSON hợp lệ dạng {translations:[{id,text}]}. " +
                "Ngữ cảnh trước: $previousContext. Ngữ cảnh sau: $nextContext. Các dòng cần dịch: $items"
            val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
                .put("generationConfig", JSONObject().put("temperature", 0.2).put("responseMimeType", "application/json"))
            val request = Request.Builder().url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent")
                .header("x-goog-api-key", geminiApiKey)
                .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType())).build()
            val responseText = http.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorText = runCatching { JSONObject(raw).optJSONObject("error")?.optString("message") }.getOrNull()
                    throw IOException("Gemini HTTP ${response.code}: ${errorText ?: raw.take(200)}")
                }
                JSONObject(raw).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)?.optString("text")
                    ?.takeIf { it.isNotBlank() } ?: throw IOException("Gemini không trả bản dịch nhóm ${batchIndex + 1}.")
            }
            val clean = responseText.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val list = runCatching { JSONObject(clean).optJSONArray("translations") }.getOrNull()
                ?: throw IOException("Gemini trả JSON dịch không hợp lệ ở nhóm ${batchIndex + 1}.")
            val expectedIds = batch.map { it.id }.toSet()
            val receivedIds = mutableSetOf<Long>()
            for (i in 0 until list.length()) {
                val row = list.optJSONObject(i)
                    ?: throw IOException("Gemini trả phần tử không hợp lệ ở nhóm ${batchIndex + 1}.")
                val id = row.optLong("id", Long.MIN_VALUE)
                val text = row.optString("text").trim()
                if (id == Long.MIN_VALUE || id !in expectedIds) {
                    throw IOException("Gemini trả ID ngoài nhóm dịch ở nhóm ${batchIndex + 1}.")
                }
                if (!receivedIds.add(id)) {
                    throw IOException("Gemini trả ID trùng lặp ở nhóm ${batchIndex + 1}.")
                }
                if (text.isBlank()) {
                    throw IOException("Gemini trả dòng dịch rỗng ở nhóm ${batchIndex + 1}.")
                }
                translated[id] = text
            }
            if (receivedIds != expectedIds) {
                throw IOException("Gemini dịch thiếu hoặc sai số dòng ở nhóm ${batchIndex + 1}; không áp dụng.")
            }
        }
        cues.map { cue -> cue.copy(translatedText = translated[cue.id] ?: throw IOException("Thiếu bản dịch #${cue.id}.")) }
    }
}
