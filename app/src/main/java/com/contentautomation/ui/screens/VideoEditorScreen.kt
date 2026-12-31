package com.contentautomation.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private val editorTools = listOf("Phụ đề", "Thuyết minh", "Nhạc nền", "Làm mờ", "Logo")

@Composable
fun VideoEditorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var durationMs by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var selectedTool by remember { mutableStateOf<String?>(null) }
    var showExportInfo by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<VideoView?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            videoUri = uri
            playing = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { player?.stopPlayback() }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF090909))) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Quay lại", tint = Color.White)
            }
            OutlinedButton(onClick = { picker.launch(arrayOf("video/*")) }) {
                Text(if (videoUri == null) "＋ Tạo mới" else "Đổi video")
            }
            Button(onClick = { showExportInfo = true }, enabled = videoUri != null) {
                Text("Xuất")
            }
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (videoUri == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Icon(Icons.Filled.FastForward, contentDescription = null, tint = Color.Gray)
                    Button(onClick = { picker.launch(arrayOf("video/*")) }) { Text("Nhập video") }
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).also { view ->
                            player = view
                            view.setVideoURI(videoUri)
                            view.setOnPreparedListener { durationMs = it.duration }
                        }
                    },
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("00:00 / " + formatTime(durationMs), color = Color.White)
            IconButton(
                enabled = videoUri != null,
                onClick = {
                    val view = player
                    if (view != null) {
                        if (view.isPlaying) { view.pause(); playing = false }
                        else { view.start(); playing = true }
                    }
                }
            ) {
                Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Phát hoặc tạm dừng", tint = Color.White)
            }
            IconButton(onClick = {}, enabled = false) {
                Icon(Icons.Filled.Undo, contentDescription = "Hoàn tác", tint = Color.DarkGray)
            }
            IconButton(onClick = {}, enabled = false) {
                Icon(Icons.Filled.Redo, contentDescription = "Làm lại", tint = Color.DarkGray)
            }
            Text("CC", color = Color.White)
        }

        Column(
            modifier = Modifier.fillMaxWidth().height(190.dp)
                .background(Color(0xFF171717)).padding(12.dp)
        ) {
            Text("DÒNG THỜI GIAN", color = Color.LightGray, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                color = Color(0xFF242424),
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(if (videoUri == null) "Chưa có video" else "Video đã nhập · Timeline",
                        color = Color.LightGray)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF111111)).padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            editorTools.forEach { tool ->
                TextButton(onClick = { selectedTool = tool }, enabled = videoUri != null) {
                    Text(tool, color = if (videoUri != null) Color.White else Color.Gray,
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    selectedTool?.let { tool ->
        AlertDialog(
            onDismissRequest = { selectedTool = null },
            title = { Text(tool) },
            text = { Text("Công cụ này đang được đặt trong khung biên tập. Logic xử lý và xuất tương ứng sẽ được nối vào pipeline MuChi ở bước tích hợp tiếp theo.") },
            confirmButton = { TextButton(onClick = { selectedTool = null }) { Text("Đóng") } }
        )
    }

    if (showExportInfo) {
        AlertDialog(
            onDismissRequest = { showExportInfo = false },
            title = { Text("Xuất video") },
            text = { Text("Khung biên tập đã nhận video. Bộ xử lý xuất video chưa được kích hoạt trong bản tích hợp này.") },
            confirmButton = { TextButton(onClick = { showExportInfo = false }) { Text("Đóng") } }
        )
    }
}

private fun formatTime(milliseconds: Int): String {
    val seconds = (milliseconds / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}
