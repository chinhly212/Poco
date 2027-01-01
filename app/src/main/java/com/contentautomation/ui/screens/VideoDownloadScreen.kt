package com.contentautomation.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.contentautomation.video.AiVideoResolvedResult
import com.contentautomation.video.AiVideoServerClient
import com.contentautomation.video.MediaStoreSaver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    var analysisRequest by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val copied = cleanVideoSourceLink(clipboard.getText()?.text.orEmpty())
        if (copied.startsWith("https://") || copied.startsWith("http://")) link = copied
    }

    // Debounce input, remove surrounding junk, then resolve automatically.
    LaunchedEffect(link, analysisRequest) {
        val cleaned = cleanVideoSourceLink(link)
        if (cleaned != link) {
            link = cleaned
            return@LaunchedEffect
        }
        if (!cleaned.startsWith("https://") && !cleaned.startsWith("http://")) return@LaunchedEffect
        delay(650)
        isAnalyzing = true
        resolved = null
        message = "Đang nhận dạng liên kết…"
        messageIsError = false
        try {
            resolved = client.resolveVideo(cleaned)
            message = "Đã nhận dạng video. Bạn có thể tải xuống."
        } catch (error: Exception) {
            message = error.message ?: "Không thể nhận dạng liên kết."
            messageIsError = true
        } finally {
            isAnalyzing = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Tải video", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Dán liên kết video. MuChi sẽ tự làm sạch và nhận dạng liên kết.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("LIÊN KẾT VIDEO", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = link,
                    onValueChange = {
                        link = it
                        resolved = null
                        message = null
                        messageIsError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Dán link TikTok, Douyin, Kuaishou…") },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(14.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            link = cleanVideoSourceLink(clipboard.getText()?.text.orEmpty())
                            resolved = null
                            message = null
                        },
                        enabled = !isDownloading
                    ) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("Dán")
                    }
                    TextButton(
                        onClick = {
                            link = cleanVideoSourceLink(link)
                            resolved = null
                            message = null
                            analysisRequest++
                        },
                        enabled = link.isNotBlank() && !isDownloading && !isAnalyzing
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("Nhận dạng lại")
                    }
                }

                if (isAnalyzing) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Đang phân tích liên kết…", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    Button(
                        onClick = { analysisRequest++ },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = link.isNotBlank() && !isDownloading,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Link, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Phân tích liên kết")
                    }
                }
            }
        }

        message?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = if (messageIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }

        resolved?.let { result ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("VIDEO ĐÃ TÌM THẤY", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(result.title ?: "Video không có tiêu đề", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Nguồn: ${result.provider}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = {
                            isDownloading = true
                            message = "Đang tải video về thư viện…"
                            messageIsError = false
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
                                    messageIsError = true
                                } finally {
                                    isDownloading = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isDownloading,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.size(8.dp))
                        } else {
                            Icon(Icons.Outlined.Download, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                        }
                        Text(if (isDownloading) "Đang tải…" else "Tải video về máy")
                    }
                }
            }
        }

        if (isDownloading) {
            Text("Không đóng ứng dụng trong khi video đang được lưu.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
    }
}

private fun cleanVideoSourceLink(raw: String): String {
    val candidate = Regex("""https?://[^\s<>"']+""")
        .find(raw.trim())
        ?.value
        .orEmpty()
    return candidate.trimEnd('.', ',', ';', ':', ')', ']', '}', '!', '?')
}
