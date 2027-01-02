package com.contentautomation.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class EditorTool(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun EditorScreen(onBack: () -> Unit) {
    var selectedTool by remember { mutableStateOf("Video") }
    var selectedMedia by remember { mutableStateOf<String?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var showMediaHint by remember { mutableStateOf(false) }
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedUri = uri
        selectedMedia = uri?.lastPathSegment ?: uri?.toString()
        showMediaHint = uri != null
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
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Quay lại",
                    tint = Color.White, modifier = Modifier.size(24.dp).clickable(onClick = onBack))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("LUNO Editor", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text("FilmCraft-inspired workspace", color = Color(0xFF9EA3AD), fontSize = 11.sp)
                }
            }
            TextButton(onClick = { }) { Text("Xuất", color = Color(0xFF9CC7FF)) }
        }

        Box(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp, vertical = 6.dp)
                .background(Color(0xFF050506), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (selectedUri != null) {
                FilmCraftVideoPreview(uri = selectedUri!!)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.VideoLibrary, contentDescription = null,
                        tint = Color(0xFF626873), modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Bản xem trước", color = Color.White, fontWeight = FontWeight.Medium)
                    Text("Thêm video để bắt đầu biên tập", color = Color(0xFF8D929B), fontSize = 12.sp)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("00:00", color = Color.White, fontSize = 12.sp)
            Text("00:00 / 00:00", color = Color(0xFFADB2BB), fontSize = 12.sp)
            Text("30 FPS", color = Color(0xFFADB2BB), fontSize = 12.sp)
        }

        Column(Modifier.fillMaxWidth().background(Color(0xFF191B20)).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("DÒNG THỜI GIAN", color = Color(0xFFADB2BB), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { mediaPicker.launch("video/*") }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = Color(0xFF9CC7FF))
                    Text("Thêm video", color = Color(0xFF9CC7FF))
                }
            }
            Box(
                Modifier.fillMaxWidth().height(58.dp)
                    .background(Color(0xFF242831), RoundedCornerShape(9.dp))
                    .clickable { mediaPicker.launch("video/*") },
                contentAlignment = Alignment.Center
            ) {
                if (selectedMedia == null) {
                    Text("+ Chọn video để thêm vào timeline", color = Color(0xFFADB2BB), fontSize = 12.sp)
                } else {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(5.dp).height(36.dp).background(Color(0xFF72A7F8), RoundedCornerShape(3.dp)))
                        Spacer(Modifier.width(8.dp))
                        Text(selectedMedia!!, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            Box(Modifier.fillMaxWidth().height(34.dp).background(Color(0xFF20232A), RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.CenterStart) {
                Text("  Âm thanh / Phụ đề", color = Color(0xFF818894), fontSize = 11.sp)
            }
            if (showMediaHint) {
                Text("Media đã được chọn cho phiên biên tập này.", color = Color(0xFF9CC7FF), fontSize = 11.sp,
                    modifier = Modifier.padding(top = 6.dp))
            }
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .background(Color(0xFF111318)).padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tools.forEach { tool ->
                val active = selectedTool == tool.title
                Surface(
                    color = if (active) Color(0xFF29466C) else Color(0xFF20232A),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable { selectedTool = tool.title }
                ) {
                    Column(Modifier.padding(horizontal = 13.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(tool.icon, contentDescription = tool.title,
                            tint = if (active) Color(0xFFBBD7FF) else Color(0xFFB4BAC4), modifier = Modifier.size(21.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(tool.title, color = if (active) Color.White else Color(0xFFB4BAC4), fontSize = 10.sp)
                    }
                }
            }
        }
        Text(
            when (selectedTool) {
                "Video" -> "Chọn video từ thiết bị để đưa vào phiên biên tập."
                "Âm thanh" -> "Bảng âm thanh sẽ được nối với engine xử lý ở giai đoạn tiếp theo."
                "Văn bản" -> "Công cụ chèn và định dạng văn bản."
                "Phụ đề" -> "Công cụ tạo và chỉnh sửa phụ đề."
                "Cắt" -> "Công cụ cắt và chia clip."
                else -> "Điều chỉnh hình ảnh và thông số clip."
            },
            color = Color(0xFF9EA3AD), fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth().background(Color(0xFF111318)).padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
        )
    }
}
