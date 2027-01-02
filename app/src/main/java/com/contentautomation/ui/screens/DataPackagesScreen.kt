package com.contentautomation.ui.screens

import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.contentautomation.ui.LunoText as Text
import com.contentautomation.video.OfflineSpeechModelManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val PackageInk = Color(0xFF20252B)
private val PackageMuted = Color(0xFF737B84)
private val PackageBorder = Color(0xFFE5E7EB)
private val PackageBlue = Color(0xFF3986C8)

@Composable
fun DataPackagesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = remember(context) { OfflineSpeechModelManager(context.applicationContext) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsEngineName by remember { mutableStateOf("Đang kiểm tra bộ máy giọng đọc…") }
    var vietnameseVoice by remember { mutableStateOf(false) }
    var chineseVoice by remember { mutableStateOf(false) }
    var ttsChecked by remember { mutableStateOf(false) }
    var modelStates by remember { mutableStateOf(emptyList<OfflineSpeechModelManager.ArtifactState>()) }
    var downloading by remember { mutableStateOf(false) }
    var progressLabel by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf(0f) }
    var packageMessage by remember { mutableStateOf("") }

    LaunchedEffect(manager) {
        modelStates = withContext(Dispatchers.IO) { manager.states() }
    }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        var disposed = false
        engine = TextToSpeech(context.applicationContext) { result ->
            if (disposed) return@TextToSpeech
            val current = engine
            if (result == TextToSpeech.SUCCESS && current != null) {
                ttsReady = true
                ttsEngineName = current.defaultEngine ?: "Bộ máy Android"
                val installedLocales = current.voices.orEmpty().map { it.locale }
                vietnameseVoice = installedLocales.any { it.language.equals("vi", true) } ||
                    current.isLanguageAvailable(Locale("vi", "VN")) >= TextToSpeech.LANG_AVAILABLE
                chineseVoice = installedLocales.any { it.language.equals("zh", true) } ||
                    current.isLanguageAvailable(Locale.SIMPLIFIED_CHINESE) >= TextToSpeech.LANG_AVAILABLE
            } else {
                ttsReady = false
                ttsEngineName = "Chưa khởi tạo được bộ máy TTS"
            }
            ttsChecked = true
        }
        onDispose {
            disposed = true
            engine?.shutdown()
        }
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFF7F8FA))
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
            "Quản lý dữ liệu dùng chung cho Editor. Các gói được lưu riêng, không bị xóa khi bạn thay video.",
            fontSize = 12.sp, color = PackageMuted
        )

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Color.White).border(1.dp, PackageBorder, RoundedCornerShape(16.dp))
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = PackageBlue)
                Text("Nhận dạng giọng nói (ASR)", fontSize = 14.sp, color = PackageInk, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "Whisper Tiny đa ngôn ngữ (~30,7 MiB) và Silero VAD (~0,85 MiB). Tệp được tải từ bản phát hành đã ghim và xác minh SHA-256 trước khi cài.",
                fontSize = 12.sp, color = PackageMuted
            )
            modelStates.forEach { state ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(state.artifact.label, modifier = Modifier.weight(1f), fontSize = 12.sp, color = PackageInk)
                    Text(
                        if (state.installed) "Tệp đã tải & xác minh" else if (state.storedBytes > 0L) "Tệp chưa hoàn chỉnh" else "Chưa tải",
                        fontSize = 11.sp,
                        color = if (state.installed) Color(0xFF23865A) else Color(0xFF9A6700)
                    )
                }
            }
            if (downloading) {
                Text(progressLabel, fontSize = 11.sp, color = PackageMuted)
                LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            }
            if (packageMessage.isNotBlank()) {
                Text(packageMessage, fontSize = 11.sp, color = PackageMuted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !downloading,
                    onClick = {
                        downloading = true
                        progress = 0f
                        packageMessage = ""
                        scope.launch {
                            try {
                                manager.downloadAll { id, done, total ->
                                    progress = done.toFloat() / total.coerceAtLeast(1L)
                                    progressLabel = (if (id == OfflineSpeechModelManager.WHISPER.id) "Whisper" else "Silero VAD") +
                                        ": ${(done / 1024)} / ${(total / 1024)} KiB"
                                }
                                packageMessage = "Đã tải đủ và xác minh SHA-256 cho cả hai tệp."
                            } catch (error: Exception) {
                                packageMessage = error.message ?: "Tải gói ASR thất bại."
                            } finally {
                                modelStates = withContext(Dispatchers.IO) { manager.states() }
                                downloading = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PackageBlue)
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Text("Tải gói ASR", color = Color.White, fontSize = 11.sp)
                }
                IconButton(
                    enabled = !downloading && modelStates.any { it.storedBytes > 0L },
                    onClick = {
                        scope.launch {
                            manager.removeAll()
                            modelStates = withContext(Dispatchers.IO) { manager.states() }
                            packageMessage = "Đã xóa các tệp model ASR đã tải."
                        }
                    }
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Xóa gói ASR", tint = PackageMuted)
                }
            }
            Text(
                "Lưu ý kỹ thuật: hiện đã có trình tải và xác minh model. Runtime whisper.cpp native chưa được nối vào Editor, nên trạng thái tải thành công chưa có nghĩa là ASR ngoại tuyến đã chạy được.",
                fontSize = 11.sp, color = Color(0xFF9A6700)
            )
        }

        PackageCategory(
            title = "Dịch nội dung",
            description = "Bản dịch hiện dùng dịch vụ AI trực tuyến. Không tải model dịch ngoại tuyến để tránh chiếm dung lượng và đi ngược cấu hình Gemini trực tuyến.",
            status = "Không cần tải gói dịch",
            icon = { Icon(Icons.Outlined.Translate, contentDescription = null, tint = PackageBlue) }
        )

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Color.White).border(1.dp, PackageBorder, RoundedCornerShape(16.dp))
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, tint = PackageBlue)
                Text("Giọng đọc (TTS)", fontSize = 14.sp, color = PackageInk, fontWeight = FontWeight.SemiBold)
            }
            Text("Dữ liệu giọng đọc do engine Android quản lý.", fontSize = 12.sp, color = PackageMuted)
            Text(if (ttsChecked) "Bộ máy: $ttsEngineName" else ttsEngineName, fontSize = 11.sp, color = PackageMuted)
            VoiceStatusLine("Tiếng Việt", if (!ttsChecked) "Đang kiểm tra…" else if (vietnameseVoice) "Đã có giọng đọc" else "Chưa có giọng đọc")
            VoiceStatusLine("Tiếng Trung giản thể", if (!ttsChecked) "Đang kiểm tra…" else if (chineseVoice) "Đã có giọng đọc" else "Chưa có giọng đọc")
            Button(
                onClick = {
                    runCatching { context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) }
                        .onFailure { Toast.makeText(context, "Không mở được trình cài dữ liệu giọng đọc Android.", Toast.LENGTH_LONG).show() }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PackageBlue)
            ) {
                Text("Tải / quản lý dữ liệu giọng đọc Android", color = Color.White, fontSize = 12.sp)
            }
            if (!ttsReady && ttsChecked) {
                Text("Không tìm thấy engine TTS hoạt động. Hãy cài hoặc bật một bộ máy Text-to-Speech trong Android.", fontSize = 11.sp, color = Color(0xFF9A6700))
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun VoiceStatusLine(language: String, status: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(language, modifier = Modifier.weight(1f), fontSize = 12.sp, color = PackageInk)
        Text(status, fontSize = 11.sp, color = if (status == "Đã có giọng đọc") Color(0xFF23865A) else PackageMuted)
    }
}

@Composable
private fun PackageCategory(
    title: String,
    description: String,
    status: String,
    icon: @Composable () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Color.White).border(1.dp, PackageBorder, RoundedCornerShape(16.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            icon()
            Text(title, fontSize = 14.sp, color = PackageInk, fontWeight = FontWeight.SemiBold)
        }
        Text(description, fontSize = 12.sp, color = PackageMuted)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Outlined.CloudDone, contentDescription = null, tint = Color(0xFF23865A))
            Text(status, fontSize = 11.sp, color = Color(0xFF23865A), fontWeight = FontWeight.Medium)
        }
    }
}
