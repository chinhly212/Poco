package com.contentautomation.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.contentautomation.ui.MainViewModel
import com.contentautomation.video.PipelineMediaProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val editorTools = listOf("Phụ đề", "Thuyết minh", "Nhạc nền", "Làm mờ", "Logo")

@Composable
fun VideoEditorScreen(vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var durationMs by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var selectedTool by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<VideoView?>(null) }
    var status by remember { mutableStateOf("Chưa có video.") }
    var busy by remember { mutableStateOf(false) }
    var exportFile by remember { mutableStateOf<File?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            videoUri = uri
            exportFile = null
            playing = false
            status = "Đã nhập video. Có thể phát hoặc tạo thuyết minh AI."
        }
    }
    val savePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { uri ->
        val source = exportFile
        if (uri != null && source != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            source.inputStream().use { it.copyTo(out) }
                        } ?: error("Không thể mở vị trí lưu video.")
                    }
                }.onSuccess { status = "Đã lưu video xuất." }
                 .onFailure { status = "Lưu video thất bại: ${it.message}" }
            }
        }
    }

    DisposableEffect(Unit) { onDispose { player?.stopPlayback() } }

    fun createVietnameseDubbing() {
        val uri = videoUri ?: return
        if (busy) return
        scope.launch {
            busy = true
            status = "Đang chuẩn bị video và kiểm tra API đã lưu…"
            try {
                val keys = vm.getSavedApiKeys()
                require(!keys["gemini"].isNullOrBlank()) { "Chưa có Gemini API key. Vào Cài đặt → API để kết nối." }
                require(!keys["deepseek"].isNullOrBlank()) { "Chưa có DeepSeek API key. Vào Cài đặt → API để kết nối." }
                val source = withContext(Dispatchers.IO) {
                    val file = File(context.cacheDir, "editor-source-${System.currentTimeMillis()}.mp4")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("Không đọc được video đã chọn.")
                    require(file.length() > 0L) { "Tệp video rỗng." }
                    file
                }
                val processor = PipelineMediaProcessor(context.applicationContext)
                status = "Đang nhận diện lời thoại bằng Gemini…"
                val transcript = processor.transcribeChinese(source, keys.getValue("gemini"))
                status = "Đang dịch lời thoại sang tiếng Việt bằng DeepSeek…"
                val translated = processor.translateToVietnamese(transcript, keys)
                val voice = File(context.cacheDir, "editor-voice-${System.currentTimeMillis()}.wav")
                status = "Đang tạo giọng đọc tiếng Việt…"
                processor.synthesizeVietnamese(translated, voice)
                val output = File(context.cacheDir, "muchi-editor-${System.currentTimeMillis()}.mp4")
                status = "Đang ghép giọng đọc vào video…"
                processor.mergeVideoAndVoice(source, voice, output)
                exportFile = output
                status = "Hoàn tất thuyết minh AI. Nhấn Xuất để lưu video."
                voice.delete()
                source.delete()
            } catch (error: Exception) {
                status = "Không thể xử lý: ${error.message ?: "Lỗi không xác định"}"
            } finally {
                busy = false
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF090909))) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Quay lại", tint = Color.White) }
            OutlinedButton(onClick = { picker.launch(arrayOf("video/*")) }, enabled = !busy) {
                Text(if (videoUri == null) "＋ Tạo mới" else "Đổi video")
            }
            Button(onClick = {
                if (exportFile != null) savePicker.launch("MuChi_Edit.mp4")
                else createVietnameseDubbing()
            }, enabled = videoUri != null && !busy) {
                Text(if (exportFile != null) "Xuất" else "Tạo thuyết minh")
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
            if (videoUri == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("▣", color = Color.Gray, style = MaterialTheme.typography.displayLarge)
                    Button(onClick = { picker.launch(arrayOf("video/*")) }) { Text("Nhập video") }
                }
            } else {
                AndroidView(
                    factory = { ctx -> VideoView(ctx).also { view ->
                        player = view
                        view.setVideoURI(videoUri)
                        view.setOnPreparedListener { durationMs = it.duration }
                    } },
                    update = { view ->
                        if (view.tag != videoUri) {
                            view.tag = videoUri
                            view.setVideoURI(videoUri)
                            view.setOnPreparedListener { durationMs = it.duration }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("00:00 / ${formatTime(durationMs)}", color = Color.White)
            IconButton(enabled = videoUri != null, onClick = {
                player?.let { if (it.isPlaying) { it.pause(); playing = false } else { it.start(); playing = true } }
            }) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Phát", tint = Color.White) }
            IconButton(onClick = {}, enabled = false) { Icon(Icons.Filled.Undo, "Hoàn tác", tint = Color.DarkGray) }
            IconButton(onClick = {}, enabled = false) { Icon(Icons.Filled.Redo, "Làm lại", tint = Color.DarkGray) }
            Text("CC", color = Color.White)
        }

        Column(Modifier.fillMaxWidth().height(170.dp).background(Color(0xFF171717)).padding(12.dp)) {
            Text("DÒNG THỜI GIAN", color = Color.LightGray, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(10.dp))
            Surface(Modifier.fillMaxWidth().weight(1f), color = Color(0xFF242424), shape = RoundedCornerShape(8.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(if (videoUri == null) "Chưa có video" else "Video đã nhập · ${formatTime(durationMs)}", color = Color.LightGray)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(status, color = if (status.startsWith("Không thể")) MaterialTheme.colorScheme.error else Color.LightGray,
                style = MaterialTheme.typography.bodySmall)
        }

        Row(
            Modifier.fillMaxWidth().background(Color(0xFF111111)).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            editorTools.forEach { tool ->
                TextButton(onClick = { selectedTool = tool }, enabled = videoUri != null && !busy) {
                    Text(tool, color = if (videoUri != null) Color.White else Color.Gray,
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }

    selectedTool?.let { tool ->
        AlertDialog(
            onDismissRequest = { selectedTool = null },
            title = { Text(tool) },
            text = { Text(if (tool == "Thuyết minh") "Dùng Gemini để nhận diện lời thoại, DeepSeek để dịch và giọng đọc tiếng Việt có sẵn trên Android để tạo bản thuyết minh." else "Công cụ ${tool.lowercase()} chưa được nối bộ xử lý trong nhánh tích hợp này.") },
            confirmButton = { TextButton(onClick = { selectedTool = null }) { Text("Đóng") } },
            dismissButton = if (tool == "Thuyết minh") ({
                TextButton(enabled = !busy, onClick = { selectedTool = null; createVietnameseDubbing() }) { Text("Bắt đầu") }
            }) else null
        )
    }
}

private fun formatTime(milliseconds: Int): String {
    val seconds = (milliseconds / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}
