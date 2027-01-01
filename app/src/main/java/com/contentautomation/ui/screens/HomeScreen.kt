package com.contentautomation.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import com.contentautomation.data.db.entity.PipelineJob
import com.contentautomation.ui.components.ScreenColumn
import com.contentautomation.ui.models.AppError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private data class LinkAnalysis(
    val title: String,
    val provider: String,
    val duration: String,
    val description: String,
    val thumbnailUrl: String?,
    val videoUrl: String,
    val availableHeights: List<Int>,
    val hasAudio: Boolean
)

private fun cleanVideoLink(raw: String): String {
    val candidate = Regex("https?://[^\\s<>\\\"']+", RegexOption.IGNORE_CASE)
        .find(raw.trim())?.value.orEmpty()
    return candidate.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '\\u3002', '\\uFF0C')
}

private fun videoProvider(raw: String): String {
    val host = runCatching {
        android.net.Uri.parse(cleanVideoLink(raw)).host.orEmpty().lowercase()
    }.getOrDefault("")
    return when {
        host.contains("douyin") -> "Douyin"
        host.contains("tiktok") -> "TikTok"
        host == "b23.tv" || host.contains("bilibili") -> "Bilibili"
        host.contains("youtube") || host == "youtu.be" -> "YouTube"
        host.contains("kuaishou") || host.contains("gifshow") -> "Kuaishou"
        host.contains("facebook") || host.contains("fb.watch") -> "Facebook"
        host.contains("instagram") -> "Instagram"
        host.isBlank() -> ""
        else -> "Tự nhận dạng nguồn"
    }
}

private suspend fun analyzeVideoLink(url: String): LinkAnalysis = withContext(Dispatchers.IO) {
    val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.MINUTES)
        .callTimeout(10, TimeUnit.MINUTES)
        .build()
    val body = JSONObject().put("url", url)
        .toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    val request = Request.Builder()
        .url("${com.contentautomation.video.AiVideoServerClient.DEFAULT_BASE_URL}/download")
        .post(body)
        .header("Accept", "application/json")
        .build()
    client.newCall(request).execute().use { response ->
        val text = response.body?.string().orEmpty()
        val json = runCatching { JSONObject(text) }.getOrNull()
        if (!response.isSuccessful) {
            throw IOException(json?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json?.optString("detail")?.takeIf { it.isNotBlank() }
                ?: "Không phân tích được liên kết (HTTP ${response.code}).")
        }
        val data = json ?: throw IOException("Máy chủ trả dữ liệu không hợp lệ.")
        if (data.optString("status") != "success") {
            throw IOException(data.optString("message", "Không tìm thấy video từ liên kết này."))
        }
        val videoUrl = data.optString("video_url")
        if (!videoUrl.startsWith("http")) throw IOException("Máy chủ không trả URL video hợp lệ.")
        val formats = data.optJSONArray("formats")
        val heights = buildList {
            if (formats != null) for (i in 0 until formats.length()) {
                val h = formats.optJSONObject(i)?.optInt("height", 0) ?: 0
                if (h > 0) add(h)
            }
        }.distinct().sortedDescending()
        LinkAnalysis(
            title = data.optString("title").ifBlank { "Video đã được nhận dạng" },
            provider = data.optString("provider").ifBlank { videoProvider(url) },
            duration = data.optString("duration").ifBlank {
                data.optString("duration_string").ifBlank { "Máy chủ chưa cung cấp" }
            },
            description = data.optString("description").ifBlank {
                data.optString("uploader").ifBlank { "Máy chủ chưa cung cấp mô tả" }
            },
            thumbnailUrl = data.optString("thumbnail").takeIf { it.startsWith("http") }
                ?: data.optString("thumbnail_url").takeIf { it.startsWith("http") },
            videoUrl = videoUrl,
            availableHeights = heights,
            hasAudio = data.has("audio_url") || data.has("audio_formats")
        )
    }
}

@Composable
fun HomeScreen(
    systemOn: Boolean,
    errors: List<AppError>,
    jobs: List<PipelineJob>,
    onToggleSystem: () -> Unit,
    onOpenWork: () -> Unit,
    onErrorAction: (AppError) -> Unit,
    onDeleteError: (String) -> Unit,
    onClearErrors: () -> Unit,
    onOpenEditor: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<LinkAnalysis?>(null) }
    var selectedQuality by remember { mutableStateOf("1080p") }
    val cleanedLink = cleanVideoLink(link)
    val detectedSource = videoProvider(link)

    ScreenColumn {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("MUCHI STUDIO", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpenEditor() },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Filled.Movie, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary)
                    Text("BIÊN TẬP VIDEO", style = MaterialTheme.typography.labelLarge)
                    Text("Trình biên tập Video", style = MaterialTheme.typography.headlineSmall)
                    Text("Biên tập video tích hợp phụ đề và thuyết minh.")
                    Button(
                        onClick = onOpenEditor,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF168FE5))
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text("  MỞ TRÌNH BIÊN TẬP")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Link, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary)
                        Text("TẢI VIDEO TỪ LIÊN KẾT", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Dán liên kết video. MUCHI sẽ tự nhận dạng nền tảng và làm sạch phần ký tự thừa.",
                        style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = link,
                        onValueChange = {
                            link = it
                            error = null
                            result = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Liên kết video") },
                        placeholder = { Text("https://...") },
                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                        trailingIcon = {
                            TextButton(onClick = {
                                val pasted = clipboard.getText()?.text.orEmpty()
                                if (pasted.isNotBlank()) link = pasted
                            }) {
                                Icon(Icons.Filled.ContentPaste, contentDescription = "Dán")
                            }
                        },
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (detectedSource.isNotBlank()) {
                        Text("Nguồn nhận dạng: $detectedSource",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary)
                    }
                    if (cleanedLink.isNotBlank() && cleanedLink != link.trim()) {
                        Text("Liên kết đã tự làm sạch phần ký tự thừa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                    Button(
                        onClick = {
                            val target = cleanVideoLink(link)
                            if (!target.startsWith("http://") && !target.startsWith("https://")) {
                                error = "Vui lòng nhập một liên kết video hợp lệ."
                                return@Button
                            }
                            loading = true
                            error = null
                            result = null
                            scope.launch {
                                try {
                                    result = analyzeVideoLink(target)
                                } catch (e: Exception) {
                                    error = e.message ?: "Phân tích liên kết thất bại."
                                } finally {
                                    loading = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !loading && cleanedLink.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF168FE5))
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(end = 10.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Text("ĐANG PHÂN TÍCH...")
                        } else {
                            Text("PHÂN TÍCH LINK")
                        }
                    }
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall)
                    }

                    result?.let { video ->
                        Divider()
                        Text("KẾT QUẢ PHÂN TÍCH", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Movie, contentDescription = null)
                                    Text(video.title, style = MaterialTheme.typography.titleMedium)
                                }
                                Text("Nguồn: ${video.provider}")
                                Text("Thời lượng: ${video.duration}")
                                Text("Mô tả: ${video.description}")
                                Text("Xem trước video sẽ hiển thị khi máy chủ trả thumbnail hoặc preview.",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text("CHỌN NỘI DUNG TẢI", style = MaterialTheme.typography.labelLarge)
                        val qualities = listOf("1080p", "720p", "480p", "360p", "Tốt nhất")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            qualities.take(3).forEach { quality ->
                                FilterChip(
                                    selected = selectedQuality == quality,
                                    onClick = { selectedQuality = quality },
                                    enabled = quality == "Tốt nhất" ||
                                        video.availableHeights.any { it >= quality.removeSuffix("p").toInt() },
                                    label = { Text(quality) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            qualities.drop(3).forEach { quality ->
                                FilterChip(
                                    selected = selectedQuality == quality,
                                    onClick = { selectedQuality = quality },
                                    enabled = quality == "Tốt nhất" || video.availableHeights.any {
                                        it >= quality.removeSuffix("p").toInt()
                                    },
                                    label = { Text(quality) }
                                )
                            }
                        }
                        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false) {
                            Icon(Icons.Filled.Movie, contentDescription = null)
                            Text("  Tải video — chờ API định dạng")
                        }
                        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false) {
                            Icon(Icons.Filled.Image, contentDescription = null)
                            Text("  Tải ảnh bìa — chờ API thumbnail")
                        }
                        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null)
                            Text("  Tải âm thanh — chờ API audio")
                        }
                    }
                }
            }
        }
    }
}
