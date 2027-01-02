package com.contentautomation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Translate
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
private val PackageBlue = Color(0xFF3986C8)

@Composable
fun DataPackagesScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize()
            .background(Color(0xFFF7F8FA))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Quay lại", tint = PackageInk)
            }
            Text("Các gói dữ liệu", fontSize = 19.sp, color = PackageInk, fontWeight = FontWeight.SemiBold)
        }

        Text(
            "Danh mục dữ liệu phục vụ Editor. Gói dùng chung được lưu độc lập với video đang chỉnh sửa.",
            fontSize = 12.sp,
            color = PackageMuted
        )

        PackageCategory(
            title = "Nhận dạng giọng nói (ASR)",
            description = "Hiện luồng nhận dạng trong Editor gửi âm thanh lên Gemini trực tuyến. Phiên bản hiện tại chưa dùng model ASR ngoại tuyến.",
            status = "Không cần tải gói ASR ở phiên bản hiện tại",
            ready = true,
            icon = { Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = PackageBlue) }
        )
        PackageCategory(
            title = "Dịch nội dung",
            description = "Dịch văn bản qua dịch vụ Gemini trực tuyến và API key đã cấu hình trong Cài đặt. Không có model dịch ngoại tuyến cần cài.",
            status = "Không cần tải gói dịch",
            ready = true,
            icon = { Icon(Icons.Outlined.Translate, contentDescription = null, tint = PackageBlue) }
        )
        PackageCategory(
            title = "Giọng đọc (TTS)",
            description = "Editor hiện dùng bộ máy Text-to-Speech có sẵn trên Android. Dữ liệu giọng Việt/Trung phụ thuộc engine và voice được cài trên điện thoại; LUNO chưa có bộ cài voice riêng.",
            status = "Dùng dữ liệu giọng đọc của Android",
            ready = false,
            icon = { Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, tint = PackageBlue) }
        )

        Spacer(Modifier.height(4.dp))
        Text(
            "Lưu ý: màn hình này hiện là danh mục và trạng thái theo luồng xử lý đang có. Chưa có trình tải/cài đặt model ngoại tuyến trong app, vì vậy không hiển thị nút Tải giả hoặc đường dẫn chưa được xác minh.",
            fontSize = 11.sp,
            color = PackageMuted
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PackageCategory(
    title: String,
    description: String,
    status: String,
    ready: Boolean,
    icon: @Composable () -> Unit
) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, PackageBorder, RoundedCornerShape(16.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            icon()
            Text(title, fontSize = 14.sp, color = PackageInk, fontWeight = FontWeight.SemiBold)
        }
        Text(description, fontSize = 12.sp, color = PackageMuted)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(
                Icons.Outlined.CloudDone,
                contentDescription = null,
                tint = if (ready) Color(0xFF23865A) else Color(0xFFB7791F)
            )
            Text(status, fontSize = 11.sp, color = if (ready) Color(0xFF23865A) else Color(0xFF9A6700), fontWeight = FontWeight.Medium)
        }
    }
}
