package com.contentautomation.ui.screens

import android.widget.Toast
import coil.compose.AsyncImage
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.contentautomation.ui.LunoText as Text
import com.contentautomation.ui.LocalLunoLanguage
import com.contentautomation.ui.translateLunoText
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
import java.util.Locale

private val DownloadBlue = Color(0xFF287FC1)
private val DownloadInk = Color(0xFF18232D)
private val DownloadMuted = Color(0xFF65727E)

@Composable
fun VideoDownloadScreen() {
    val context = LocalContext.current
    val language = LocalLunoLanguage.current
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

    LaunchedEffect(analysisRequest) {
        if (analysisRequest == 0) return@LaunchedEffect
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
            .background(Color(0xFFF2F4F7))
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Tải video", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, color = DownloadInk)
            Text("Dán liên kết, nhận dạng và tải video về thiết bị.",
                style = MaterialTheme.typography.bodyMedium, color = DownloadMuted)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFCFE)),
                    border = BorderStroke(1.dp, Color(0xFFE8EDF2)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(Modifier.size(42.dp), shape = RoundedCornerShape(13.dp), color = Color(0xFFEAF4FC)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Link, null, tint = DownloadBlue)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text("LIÊN KẾT VIDEO", fontWeight = FontWeight.Bold, color = DownloadInk)
                        Text("Dán link video công khai", style = MaterialTheme.typography.bodySmall, color = DownloadMuted)
                    }
                    if (resolved != null) {
                        Surface(shape = CircleShape, color = Color(0xFFE8F6EF)) {
                            Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.CheckCircle, null, tint = Color(0xFF21865A), modifier = Modifier.size(14.dp))
                                Text("Đã nhận dạng", style = MaterialTheme.typography.labelSmall, color = Color(0xFF21865A))
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it; resolved = null; message = null; messageIsError = false },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Dán liên kết video tại đây…") },
                    minLines = 2,
                    maxLines = 3,
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(15.dp)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        Modifier.weight(1f).clickable(enabled = !isDownloading) {
                            val pasted = cleanVideoSourceLink(clipboard.getText()?.text.orEmpty())
                            if (pasted.isNotBlank()) {
                                link = pasted; resolved = null; message = null; messageIsError = false
                            } else Toast.makeText(context, translateLunoText("Bộ nhớ tạm không có liên kết hợp lệ.", language), Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp), color = Color(0xFFF2F6FA)
                    ) {
                        Row(Modifier.padding(vertical = 11.dp), horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.ContentPaste, null, tint = DownloadBlue, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(6.dp)); Text("Dán link", color = DownloadBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        Modifier.weight(1f).clickable(enabled = link.isNotBlank() && !isAnalyzing && !isDownloading) {
                            link = cleanVideoSourceLink(link); resolved = null; message = null; analysisRequest++
                        },
                        shape = RoundedCornerShape(12.dp), color = Color(0xFFF2F6FA)
                    ) {
                        Row(Modifier.padding(vertical = 11.dp), horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Refresh, null, tint = DownloadBlue, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(6.dp)); Text("Phân tích lại", color = DownloadBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Button(
                    onClick = { analysisRequest++ },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = link.isNotBlank() && !isDownloading && !isAnalyzing,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isAnalyzing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    else Icon(Icons.Outlined.Link, null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (isAnalyzing) "Đang phân tích link…" else "Phân tích link")
                    }
                }
        
                message?.let { status ->
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp),
                color = if (messageIsError) MaterialTheme.colorScheme.errorContainer else Color(0xFFEAF4FB)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (isAnalyzing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(status, style = MaterialTheme.typography.bodySmall,
                        color = if (messageIsError) MaterialTheme.colorScheme.onErrorContainer else DownloadInk)
                }
            }
        }

        resolved?.let { result ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Outlined.VideoFile, null, tint = DownloadBlue, modifier = Modifier.size(19.dp))
                        Text("THÔNG TIN VIDEO", fontWeight = FontWeight.Bold, color = DownloadBlue)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        if (!result.thumbnail.isNullOrBlank()) {
                            AsyncImage(model = result.thumbnail, contentDescription = "Ảnh xem trước video",
                                modifier = Modifier.size(width = 116.dp, height = 78.dp).clip(RoundedCornerShape(12.dp)))
                        } else {
                            Surface(Modifier.size(width = 116.dp, height = 78.dp),
                                shape = RoundedCornerShape(12.dp), color = Color(0xFFEAF0F5)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.VideoFile, null, tint = DownloadMuted, modifier = Modifier.size(30.dp))
                                }
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(result.title ?: "Video không có tiêu đề", color = DownloadInk,
                                fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                            Text("Nguồn: ${result.provider}", color = DownloadMuted, style = MaterialTheme.typography.bodySmall)
                            Text("${result.formats.size} định dạng khả dụng", color = DownloadMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Divider(color = Color(0xFFE5EAF0))
                    Text("CHỌN CHẤT LƯỢNG", fontWeight = FontWeight.Bold, color = DownloadInk)
                    result.formats.forEach { format ->
                        val selected = selectedFormat?.url == format.url
                        Surface(
                            Modifier.fillMaxWidth().clickable(enabled = !isDownloading) { selectedFormat = format },
                            shape = RoundedCornerShape(13.dp),
                            color = if (selected) Color(0xFFEAF4FC) else Color(0xFFF7F9FB),
                            border = BorderStroke(
                                if (selected) 1.3.dp else 1.dp,
                                if (selected) DownloadBlue else Color(0xFFE5EAF0))
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                Icon(if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.VideoFile, null,
                                    tint = if (selected) DownloadBlue else DownloadMuted, modifier = Modifier.size(20.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(format.label, color = DownloadInk, fontWeight = FontWeight.SemiBold)
                                    val details = buildList {
                                        if (format.extension.isNotBlank()) add(format.extension.uppercase(Locale.ROOT))
                                        format.fileSize?.takeIf { it > 0L }?.let {
                                            add(String.format(Locale.getDefault(), "%.1f MB", it / 1048576.0))
                                        }
                                    }.joinToString(" · ")
                                    if (details.isNotBlank()) Text(details, color = DownloadMuted, style = MaterialTheme.typography.bodySmall)
                                }
                                if (selected) Text("Đã chọn", color = DownloadBlue,
                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val chosen = selectedFormat ?: result.formats.firstOrNull()
                            if (chosen == null) {
                                message = "Không có định dạng video để tải."; messageIsError = true
                                return@Button
                            }
                            isDownloading = true
                            message = "Đang tải video về thư viện…"; messageIsError = false
                            scope.launch {
                                try {
                                    val displayName = (result.title ?: "MuChi_video")
                                        .replace(Regex("""[\\/:*?"<>|]"""), "_").take(90)
                                    val saved = client.downloadResolvedVideoToGallery(
                                        videoUrl = chosen.url, saver = saver, displayName = displayName,
                                        provider = result.provider, title = result.title, sourceUrl = link)
                                    message = "Đã lưu video vào thư viện Movies."
                                    Toast.makeText(context, translateLunoText("Đã lưu video: $saved", language), Toast.LENGTH_LONG).show()
                                } catch (error: Exception) {
                                    message = error.message ?: "Tải video thất bại."; messageIsError = true
                                } finally { isDownloading = false }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(49.dp),
                        enabled = !isDownloading && selectedFormat != null,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isDownloading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        else Icon(Icons.Outlined.Download, null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (isDownloading) "Đang tải video…" else "Tải video về máy")
                    }
                    if (isDownloading) Text("Giữ MuChi mở trong khi video đang được lưu.",
                        color = DownloadMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    border = BorderStroke(1.dp, Color(0xFFE8EDF2)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.VideoFile, null, tint = DownloadBlue)
                            Text("HƯỚNG DẪN SỬ DỤNG", color = DownloadInk, fontWeight = FontWeight.Bold)
                        }
                        InstructionStep("1", "Mở Douyin, Kuaishou, Bilibili… Nhấn Chia sẻ rồi sao chép URL video.")
                        Divider(color = Color(0xFFE5EAF0))
                        InstructionStep("2", "Dán URL vào ô nhập phía trên, sau đó nhấn “Phân tích link”.")
                        Divider(color = Color(0xFFE5EAF0))
                        InstructionStep("3", "Chọn định dạng hoặc chất lượng phù hợp rồi nhấn tải xuống. Video sẽ được lưu trực tiếp vào máy.")
                    }
                }
            }
        }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun InstructionStep(number: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            modifier = Modifier.size(26.dp),
            shape = CircleShape,
            color = Color(0xFFEAF4FC)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(number, color = DownloadBlue, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium)
            }
        }
        Text(
            description,
            modifier = Modifier.weight(1f),
            color = DownloadMuted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

private fun cleanVideoSourceLink(raw: String): String {
    val candidate = Regex("""https?://[^\s<>"']+""")
        .find(raw.trim())
        ?.value
        .orEmpty()
    return candidate.trimEnd('.', ',', ';', ':', ')', ']', '}', '!', '?')
}
