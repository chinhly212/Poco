package com.contentautomation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contentautomation.ui.LunoText as Text

private val PackageInk = Color(0xFF20252B)
private val PackageMuted = Color(0xFF737B84)
private val PackageBorder = Color(0xFFE5E7EB)

@Composable
fun DataPackagesScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFFF7F8FA)).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Quay lại", tint = PackageInk)
            }
            Text("Các gói dữ liệu", fontSize = 19.sp, color = PackageInk, fontWeight = FontWeight.SemiBold)
        }

        Text(
            "Các gói đã tải sẽ được lưu riêng, không bị xóa khi bạn đổi video.",
            fontSize = 12.sp,
            color = PackageMuted
        )

        PackageCategory(
            title = "Nhận dạng giọng nói",
            description = "Gói ASR dùng để nhận diện lời nói trong video.",
            icon = { Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = Color(0xFF3986C8)) },
            status = "Chưa có gói ngoại tuyến được đăng ký"
        )
        PackageCategory(
            title = "Dịch nội dung",
            description = "LUNO hiện dùng Gemini trực tuyến; dịch bằng Gemini không cần tải gói dịch ngoại tuyến.",
            icon = { Icon(Icons.Outlined.Translate, contentDescription = null, tint = Color(0xFF3986C8)) },
            status = "Dùng kết nối Internet và cấu hình Gemini API"
        )
        PackageCategory(
            title = "Giọng đọc",
            description = "Gói TTS tạo giọng đọc tiếng Việt hoặc tiếng Trung.",
            icon = { Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, tint = Color(0xFF3986C8)) },
            status = "Chưa có gói giọng đọc được đăng ký"
        )
    }
}

@Composable
private fun PackageCategory(
    title: String,
    description: String,
    icon: @Composable () -> Unit,
    status: String
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, PackageBorder, RoundedCornerShape(16.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            icon()
            Text(title, fontSize = 14.sp, color = PackageInk, fontWeight = FontWeight.SemiBold)
        }
        Text(description, fontSize = 12.sp, color = PackageMuted)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(status, modifier = Modifier.weight(1f), fontSize = 11.sp, color = PackageMuted)
            Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = PackageMuted)
        }
    }
}
