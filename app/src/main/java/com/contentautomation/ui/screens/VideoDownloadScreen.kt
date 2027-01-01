package com.contentautomation.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.contentautomation.video.AiVideoResolvedResult
import com.contentautomation.video.AiVideoServerClient
import com.contentautomation.video.MediaStoreSaver
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

@Composable
fun VideoDownloadScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val client = remember { AiVideoServerClient() }
    val saver = remember(context) { MediaStoreSaver(context.applicationContext) }

    var link by remember { mutableStateOf("") }
    var resolved by remember { mutableStateOf<AiVideoResolvedResult?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    // Pick up a valid video URL copied before opening this screen.
    LaunchedEffect(Unit) {
        val copied = clipboard.getText()?.text.orEmpty()
        val cleaned = cleanVideoSourceLink(copied)
        if (cleaned.startsWith("http://") || cleaned.startsWith("https://")) {
            link = cleaned
        }
    }

    // Automatically clean and resolve a link after the user pastes or finishes typing.
    LaunchedEffect(link) {
        val cleaned = cleanVideoSourceLink(link)
        if (cleaned != link) {
            link = cleaned
            return@LaunchedEffect
        }
        if (!cleaned.startsWith("https://") && !cleaned.startsWith("http://")) return@LaunchedEffect
        delay(700)
        if (link != cleaned || isAnalyzing || isDownloading) return@LaunchedEffect
        resolved = null
        message = null
        isAnalyzing = true
        try {
            resolved = client.resolveVideo(cleaned)
            message = "Đã tự động nhận dạng liên kết."
        } catch (error: Exception) {
            message = error.message ?: "Không thể nhận dạng liên kết."
        } finally {
            isAnalyzing = false
        }
    }

    fun analyze() {
        val cleaned = cleanVideoSourceLink(link)
        if (cleaned.isBlank()) {
            message = "Hãy nhập liên kết video trước."
            return
        }
        link = cleaned
        resolved = null
        message = null
        isAnalyzing = true
        scope.launch {
            try {
                resolved = client.resolveVideo(cleaned)
                message = "Phân tích liên kết thành công."
            } catch (error: Exception) {
                message = error.message ?: "Không thể phân tích liên kết."
            } finally {
                isAnalyzing = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Trình tải video", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Dán hoặc nhập liên kết Douyin, TikTok, Kuaishou, Bilibili, YouTube và nền tảng máy chủ hỗ trợ. Link thừa sẽ được tự động loại bỏ và phân tích.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = link,
            onValueChange = {
                link = it
                resolved = null
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Dán liên kết video tại đây") },
            placeholder = { Text("https://...") },
            minLines = 2,
            maxLines = 4,
            enabled = !isAnalyzing && !isDownloading
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(
                onClick = {
                    link = cleanVideoSourceLink(clipboard.getText()?.text.orEmpty())
                    resolved = null
                    message = null
                },
                enabled = !isAnalyzing && !isDownloading
            ) { Text("Dán liên kết") }

            Button(
                onClick = { analyze() },
                enabled = !isAnalyzing && !isDownloading && link.isNotBlank()
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(end = 8.dp),
                        strokeWidth = 2.dp
                    )
                }
                Text(if (isAnalyzing) "Đang phân tích..." else "Phân tích link")
            }
        }

        message?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = if (resolved != null) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
        }

        resolved?.let { result ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("KẾT QUẢ PHÂN TÍCH", style = MaterialTheme.typography.titleMedium)
                    Text(result.title ?: "Video đã được nhận dạng", style = MaterialTheme.typography.titleSmall)
                    Text("Nguồn: ${result.provider}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Máy chủ đã tìm thấy video. Nhấn nút bên dưới để lưu vào thư mục Movies.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            isDownloading = true
                            message = null
                            scope.launch {
                                try {
                                    val displayName = (result.title ?: "MuChi_video")
                                        .replace(Regex("""[\\/:*?"<>|]"""), "_")
                                        .take(90)
                                    val saved = client.downloadResolvedVideoToGallery(
                                        videoUrl = result.videoUrl,
                                        saver = saver,
                                        displayName = displayName,
                                        provider = result.provider,
                                        title = result.title,
                                        sourceUrl = link
                                    )
                                    message = "Đã lưu video vào thư viện Movies."
                                    Toast.makeText(context, "Đã lưu video: $saved", Toast.LENGTH_LONG).show()
                                } catch (error: Exception) {
                                    message = error.message ?: "Tải video thất bại."
                                } finally {
                                    isDownloading = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isDownloading
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(end = 8.dp),
                                strokeWidth = 2.dp
                            )
                        }
                        Text(if (isDownloading) "Đang tải video..." else "Tải video")
                    }
                }
            }
        }

        if (isDownloading) {
            Text("Đang tải và lưu video vào thư viện Movies. Vui lòng không đóng ứng dụng.")
        }
    }
}

private fun cleanVideoSourceLink(raw: String): String {
    val candidate = Regex("""https?://[^\s<>"']+""")
        .find(raw.trim())
        ?.value
        .orEmpty()
    return candidate.trimEnd('.', ',', ';', ':', ')', ']', '}', '!', '?')
}
