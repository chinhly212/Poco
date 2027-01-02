package com.contentautomation.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contentautomation.video.MediaStoreSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import android.media.MediaMetadataRetriever

private data class EditorTool(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun EditorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saver = remember(context) { MediaStoreSaver(context.applicationContext) }
    var selectedTool by remember { mutableStateOf("Video") }
    var selectedMedia by remember { mutableStateOf<String?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    val selectedAudioTracks = remember { mutableStateListOf<Pair<Uri, String>>() }
    val selectedAudioName = selectedAudioTracks.joinToString(", ") { it.second }.ifBlank { null }
    var textTrackContent by remember { mutableStateOf("") }
    var musicVolume by remember { mutableFloatStateOf(1f) }
    var originalAudioVolume by remember { mutableFloatStateOf(1f) }
    var sourceHasAudio by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var blurOnExport by remember { mutableStateOf(false) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var trimStartMs by remember { mutableLongStateOf(0L) }
    var trimEndMs by remember { mutableLongStateOf(0L) }
    var playheadMs by remember { mutableLongStateOf(0L) }
    val clipSegments = remember { mutableStateListOf<EditorClipSegment>() }
    var selectedClipId by remember { mutableStateOf<Long?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            selectedUri = uri
            selectedMedia = uri.lastPathSegment?.substringAfterLast('/') ?: "Video đã chọn"
            scope.launch {
                val metadata = withContext(Dispatchers.IO) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
                        duration to hasAudio
                    } finally { retriever.release() }
                }
                durationMs = metadata.first
                sourceHasAudio = metadata.second
                trimStartMs = 0L
                trimEndMs = metadata.first
                playheadMs = 0L
                clipSegments.clear()
                clipSegments.addAll(EditorClipSegments.single(metadata.first))
                selectedClipId = clipSegments.firstOrNull()?.id
            }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Âm thanh ${selectedAudioTracks.size + 1}"
            if (selectedAudioTracks.none { it.first == uri }) selectedAudioTracks.add(uri to name)
        }
    }
    val tools = listOf(
        EditorTool("Video", Icons.Outlined.VideoLibrary),
        EditorTool("Âm thanh", Icons.Outlined.MusicNote),
        EditorTool("Văn bản", Icons.Outlined.TextFields),
        EditorTool("Phụ đề", Icons.Outlined.Subtitles),
        EditorTool("Cắt", Icons.Outlined.ContentCut),
        EditorTool("Điều chỉnh", Icons.Outlined.Tune)
    )

    Column(Modifier.fillMaxSize().background(Color(0xFF101114))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Quay lại",
                    tint = Color.White, modifier = Modifier.size(24.dp).clickable(onClick = onBack))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("LUNO Editor", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text("Phiên biên tập tạm thời", color = Color(0xFF9EA3AD), fontSize = 11.sp)
                }
            }
            TextButton(enabled = selectedUri != null && clipSegments.isNotEmpty() && !isExporting, onClick = {
                val uri = selectedUri ?: return@TextButton
                isExporting = true
                scope.launch {
                    val result = runCatching {
                        val rendered = withContext(Dispatchers.IO) {
                            val input = File(context.cacheDir, "luno_editor_input.mp4")
                            val output = File(context.cacheDir, "luno_editor_output.mp4")
                            val musicFiles = selectedAudioTracks.mapIndexed { index, _ -> File(context.cacheDir, "luno_editor_music_$index.tmp").also { it.delete() } }
                            input.delete()
                            output.delete()
                            try {
                                context.contentResolver.openInputStream(uri)?.use { source ->
                                    input.outputStream().use { destination -> source.copyTo(destination) }
                                } ?: error("Không mở được video đã chọn.")
                                check(input.length() > 0L) { "Video nguồn không có dữ liệu." }
                                musicFiles.forEachIndexed { index, music ->
                                    context.contentResolver.openInputStream(selectedAudioTracks[index].first)?.use { source ->
                                        music.outputStream().use { destination -> source.copyTo(destination) }
                                    } ?: error("Không mở được tệp âm thanh: ${selectedAudioTracks[index].second}")
                                    check(music.length() > 0L) { "Tệp âm thanh không có dữ liệu." }
                                }
                                EditorSegmentRenderProcessor.render(
                                    source = input,
                                    output = output,
                                    segments = clipSegments.toList(),
                                    musicTracks = musicFiles,
                                    blur = blurOnExport,
                                    musicVolume = musicVolume,
                                    originalAudioVolume = originalAudioVolume,
                                    sourceHasAudio = sourceHasAudio
                                )
                                output
                            } catch (error: Exception) {
                                input.delete()
                                output.delete()
                                throw error
                            } finally {
                                input.delete()
                                musicFiles.forEach { it.delete() }
                            }
                        }
                        try {
                            saver.saveVideoToGallery(rendered, "LUNO_Edit_" + System.currentTimeMillis() + ".mp4")
                        } finally {
                            rendered.delete()
                        }
                    }
                    isExporting = false
                    result.onSuccess {
                        Toast.makeText(context, "Đã xuất video vào thư mục Movies.", Toast.LENGTH_LONG).show()
                    }.onFailure {
                        Toast.makeText(context, it.message ?: "Xuất video thất bại.", Toast.LENGTH_LONG).show()
                    }
                }
            }) {
                if (isExporting) CircularProgressIndicator(Modifier.size(16.dp), color = Color(0xFF9CC7FF), strokeWidth = 2.dp)
                else Text("Xuất", color = Color(0xFF9CC7FF))
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp, vertical = 6.dp)
            .background(Color(0xFF050506), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            if (selectedUri != null) FilmCraftVideoPreview(uri = selectedUri!!)
            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = Color(0xFF626873), modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(10.dp))
                Text("Bản xem trước", color = Color.White, fontWeight = FontWeight.Medium)
                Text("Thêm video để bắt đầu biên tập", color = Color(0xFF8D929B), fontSize = 12.sp)
                TextButton(onClick = { mediaPicker.launch(arrayOf("video/*")) }) { Text("Chọn video", color = Color(0xFF9CC7FF)) }
            }
        }

        Column(Modifier.fillMaxWidth().background(Color(0xFF191B20)).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("DÒNG THỜI GIAN", color = Color(0xFFADB2BB), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { mediaPicker.launch(arrayOf("video/*")) }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = Color(0xFF9CC7FF))
                    Text("Thêm video", color = Color(0xFF9CC7FF))
                }
            }
            if (selectedUri == null) {
                Box(Modifier.fillMaxWidth().height(72.dp).background(Color(0xFF242831), RoundedCornerShape(9.dp))
                    .clickable { mediaPicker.launch(arrayOf("video/*")) }, contentAlignment = Alignment.Center) {
                    Text("+ Chọn video để thêm vào timeline", color = Color(0xFFADB2BB), fontSize = 12.sp)
                }
            } else {
                FilmCraftTimelineView(
                    durationMs = durationMs,
                    trimStartMs = clipSegments.firstOrNull()?.sourceStartMs ?: 0L,
                    trimEndMs = clipSegments.lastOrNull()?.sourceEndMs ?: 0L,
                    playheadMs = playheadMs,
                    onPlayheadChange = { playheadMs = it },
                    modifier = Modifier.fillMaxWidth().height(92.dp)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    enabled = clipSegments.any { it.id == selectedClipId && playheadMs > it.sourceStartMs && playheadMs < it.sourceEndMs } && !isExporting,
                    onClick = {
                        val before = clipSegments.toList()
                        val updated = EditorClipSegments.split(before, selectedClipId, playheadMs)
                        if (updated != before) {
                            clipSegments.clear()
                            clipSegments.addAll(updated)
                            selectedClipId = updated.firstOrNull { it.sourceEndMs == playheadMs }?.id
                        }
                    }
                ) { Text("Chia tại playhead", color = Color(0xFF9CC7FF), fontSize = 11.sp) }
                TextButton(
                    enabled = selectedClipId != null && !isExporting,
                    onClick = {
                        val updated = EditorClipSegments.delete(clipSegments.toList(), selectedClipId)
                        clipSegments.clear()
                        clipSegments.addAll(updated)
                        selectedClipId = updated.firstOrNull()?.id
                    }
                ) { Text("Xóa đoạn", color = Color(0xFFFF9A9A), fontSize = 11.sp) }
                Spacer(Modifier.weight(1f))
                Text("${clipSegments.size} đoạn", color = Color(0xFFADB2BB), fontSize = 10.sp)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                clipSegments.forEachIndexed { index, clip ->
                    Surface(
                        color = if (clip.id == selectedClipId) Color(0xFF315D91) else Color(0xFF292E38),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.clickable {
                            selectedClipId = clip.id
                            playheadMs = clip.sourceStartMs
                        }
                    ) {
                        Text("Đoạn ${index + 1} · ${FilmCraftTimelineMath.clock(clip.sourceStartMs * (TPS / 1000L))}",
                            color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                    }
                }
            }
            EditorTrackLanes(videoClipCount = clipSegments.size, audioTrackName = selectedAudioName, textTrackContent = textTrackContent, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(7.dp))
            Box(Modifier.fillMaxWidth().height(34.dp).background(Color(0xFF20232A), RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.CenterStart) {
                Text("  Âm thanh: " + (selectedAudioName ?: "chưa thêm") + "  ·  Phụ đề: chưa thêm",
                    color = Color(0xFF818894), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .background(Color(0xFF111318)).padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tools.forEach { tool ->
                val active = selectedTool == tool.title
                Surface(color = if (active) Color(0xFF29466C) else Color(0xFF20232A),
                    shape = RoundedCornerShape(10.dp), modifier = Modifier.clickable { selectedTool = tool.title }) {
                    Column(Modifier.padding(horizontal = 13.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(tool.icon, contentDescription = tool.title,
                            tint = if (active) Color(0xFFBBD7FF) else Color(0xFFB4BAC4), modifier = Modifier.size(21.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(tool.title, color = if (active) Color.White else Color(0xFFB4BAC4), fontSize = 10.sp)
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(Color(0xFF111318)).padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(when (selectedTool) {
                "Video" -> "Nguồn video: " + (selectedMedia ?: "chưa chọn")
                "Âm thanh" -> if (selectedAudioName == null) "Chọn nhạc nền để phối cùng âm thanh video." else "Nhạc nền: $selectedAudioName"
                "Văn bản" -> if (textTrackContent.isBlank()) "Tạo nội dung cho track văn bản tạm thời." else "Track văn bản: $textTrackContent"
                "Phụ đề" -> "Phụ đề chưa được đồng bộ với engine dựng."
                "Cắt" -> "Chọn một đoạn, đặt playhead bên trong đoạn rồi chia; có thể xóa đoạn đã chọn."
                else -> "Hiệu ứng áp dụng trực tiếp khi xuất video."
            }, color = Color(0xFF9EA3AD), fontSize = 11.sp)
            if (selectedTool == "Văn bản") {
                OutlinedTextField(
                    value = textTrackContent,
                    onValueChange = { textTrackContent = it.take(180) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Nội dung track văn bản", color = Color(0xFFADB2BB)) },
                    placeholder = { Text("Nhập chữ hiển thị trong video", color = Color(0xFF777F8B)) }
                )
                Text("Nội dung hiện được quản lý trong track tạm; chưa được ghép vào file xuất.",
                    color = Color(0xFFFFC978), fontSize = 10.sp)
            }
            if (selectedTool == "Âm thanh") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(enabled = !isExporting, onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                        Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = Color(0xFF9CC7FF))
                        Text(if (selectedAudioName == null) "Chọn nhạc nền" else "Đổi nhạc", color = Color(0xFF9CC7FF))
                    }
                    if (selectedAudioTracks.isNotEmpty()) {
                        TextButton(enabled = !isExporting, onClick = { selectedAudioTracks.clear() }) { Text("Gỡ tất cả", color = Color(0xFFFF9A9A)) }
                    }
                }
                Text("Mỗi track nhạc được lặp độc lập và trộn cùng âm thanh gốc khi xuất.",
                    color = Color(0xFF8D929B), fontSize = 10.sp)
                Text("Âm lượng nhạc: ${(musicVolume * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                Slider(
                    value = musicVolume,
                    onValueChange = { musicVolume = it.coerceIn(0f, 2f) },
                    valueRange = 0f..2f,
                    enabled = selectedAudioTracks.isNotEmpty() && !isExporting
                )
                Text("Âm lượng âm thanh gốc: ${(originalAudioVolume * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                Slider(
                    value = originalAudioVolume,
                    onValueChange = { originalAudioVolume = it.coerceIn(0f, 2f) },
                    valueRange = 0f..2f,
                    enabled = selectedAudioTracks.isNotEmpty() && sourceHasAudio && !isExporting
                )
            }
            if (selectedTool == "Cắt" && durationMs > 0L) {
                val activeClip = clipSegments.firstOrNull { it.id == selectedClipId }
                Text(
                    if (activeClip == null) "Không còn đoạn video. Hãy thêm lại video để tiếp tục."
                    else "Đoạn đang chọn: ${FilmCraftTimelineMath.clock(activeClip.sourceStartMs * (TPS / 1000L))} – ${FilmCraftTimelineMath.clock(activeClip.sourceEndMs * (TPS / 1000L))}",
                    color = Color.White, fontSize = 11.sp
                )
                Text("Kéo playhead đến vị trí cần chia, sau đó nhấn Chia tại playhead. Đoạn bị xóa sẽ không xuất hiện trong video cuối.",
                    color = Color(0xFF9CC7FF), fontSize = 10.sp)
            }
            if (selectedTool == "Điều chỉnh") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = blurOnExport, onCheckedChange = { blurOnExport = it })
                    Text("Làm mờ video khi xuất", color = Color.White, fontSize = 12.sp)
                }
            }
        }
    }
}
