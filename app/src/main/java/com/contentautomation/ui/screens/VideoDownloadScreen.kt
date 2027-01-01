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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.contentautomation.video.AiVideoResolvedResult
import com.contentautomation.video.AiVideoFormat
import com.contentautomation.video.AiVideoServerClient
import com.contentautomation.video.MediaStoreSaver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val DownloadBlue = Color(0xFF287FC1)
private val DownloadInk = Color(0xFF18232D)
private val DownloadMuted = Color(0xFF65727E)

@Composable
fun VideoDownloadScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val client = remember { AiVideoServerClient() }
    val saver = remember(context) { MediaStoreSaver(context.applicationContext) }

    var link by remember { mutableStateOf("") }
    var resolved by remember { mutableStateOf<AiVideoResolvedResult?>(null) }
    var selectedFormat by remember { mutableStateOf<AiVideoFormat?>(null) }

    LaunchedEffect(resolved) {
        selectedFormat = resolved?.formats?.firstOrNull()
    }
    var isAnalyzing by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var analysisRequest by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val copied = cleanVideoSourceLink(clipboard.getText()?.text.orEmpty())
        if (copied.startsWith("https://") || copied.startsWith("http://")) link = copied
    }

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
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Page heading
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Trình tải video",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "Dán liên kết để nhận dạng và lưu video về thiết bị.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Main download panel
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFE8F4FC), Color(0xFFF2F7FB), Color(0xFFEAF1F8))
                            ),
                            RoundedCornerShape(18.dp)
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            modifier = Modifier.size(48.dp),
                            shadowElevation = 1.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Download,
                                    contentDescription = null,
                                    tint = DownloadBlue,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "TẢI VIDEO",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = DownloadBlue
                            )
                            Text(
                                "Dán link video vào khung bên dưới",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = DownloadInk
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        "LIÊN KẾT VIDEO",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = DownloadInk
                    )
                    OutlinedTextField(
                        value = link,
                        onValueChange = {
                            link = it
                            resolved = null
                            message = null
                            messageIsError = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("https://…") },
                        minLines = 3,
                        maxLines = 5,
                        enabled = !isDownloading,
                        shape = RoundedCornerShape(15.dp)
                    )
                    Text(
                        "Hỗ trợ liên kết video TikTok, Douyin, Kuaishou và các nguồn máy chủ nhận dạng được.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DownloadMuted
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val pasted = cleanVideoSourceLink(clipboard.getText()?.text.orEmpty())
                            if (pasted.isNotBlank()) {
                                link = pasted
                                resolved = null
                                message = null
                                messageIsError = false
                            } else {
                                Toast.makeText(context, "Bộ nhớ tạm không có liên kết hợp lệ.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !isDownloading,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(7.dp))
                        Text("Dán liên kết")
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
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("Làm mới")
                    }
                }

                Button(
                    onClick = { analysisRequest++ },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = link.isNotBlank() && !isDownloading && !isAnalyzing,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Outlined.Link, contentDescription = null)
                    }
                    Spacer(Modifier.size(8.dp))
                    Text(if (isAnalyzing) "Đang phân tích…" else "Phân tích liên kết")
                }
            }
        }

        // Analysis state
        message?.let { status ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (messageIsError) MaterialTheme.colorScheme.errorContainer else Color(0xFFEAF4FB)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp)
                    }
                    Text(
                        status,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (messageIsError) MaterialTheme.colorScheme.onErrorContainer else DownloadInk
                    )
                }
            }
        }

        // Resolved video result
        resolved?.let { result ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "KẾT QUẢ NHẬN DẠNG",
                        style = MaterialTheme.typography.labelLarge,
                        color = DownloadBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        result.title ?: "Video không có tiêu đề",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = DownloadInk
                    )
                    Text(
                        "Nguồn: ${result.provider}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DownloadMuted
                    )
                    Text(
                        "CHỌN CHẤT LƯỢNG",
                        style = MaterialTheme.typography.labelLarge,
                        color = DownloadInk,
                        fontWeight = FontWeight.Bold
                    )
                    result.formats.forEach { format ->
                        val isSelected = selectedFormat?.url == format.url
                        TextButton(
                            onClick = { selectedFormat = format },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isDownloading
                        ) {
                            Text(
                                text = buildString {
                                    append(if (isSelected) "✓ " else "○ ")
                                    append(format.label)
                                    if (format.extension.isNotBlank()) append(" · ${format.extension.uppercase()}")
                                    format.fileSize?.let { size ->
                                        append(" · ")
                                        append(String.format(java.util.Locale.getDefault(), "%.1f MB", size / 1048576.0))
                                    }
                                },
                                color = if (isSelected) DownloadBlue else DownloadInk
                            )
                        }
                    }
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
                                        videoUrl = selectedFormat?.url ?: result.videoUrl,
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
                        } else {
                            Icon(Icons.Outlined.Download, contentDescription = null)
                        }
                        Spacer(Modifier.size(8.dp))
                        Text(if (isDownloading) "Đang tải video…" else "Tải video về máy")
                    }
                }
            }
        }

        if (isDownloading) {
            Text(
                "Không đóng ứng dụng trong khi video đang được lưu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

private fun cleanVideoSourceLink(raw: String): String {
    val candidate = Regex("""https?://[^\s<>"']+""")
        .find(raw.trim())
        ?.value
        .orEmpty()
    return candidate.trimEnd('.', ',', ';', ':', ')', ']', '}', '!', '?')
}
