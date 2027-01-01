package com.contentautomation.ui.screens

import android.content.ContentValues
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Undo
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

private val editorTools = listOf("Phụ đề", "Thuyết minh", "Nhạc nền", "Làm mờ", "Logo")

@Composable
fun VideoEditorScreen(vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val processor = remember(context) { PipelineMediaProcessor(context.applicationContext) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var sourceFile by remember { mutableStateOf<File?>(null) }
    var durationMs by remember { mutableIntStateOf(0) }
    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }
    var previewFullscreen by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var playerPrepared by remember { mutableStateOf(false) }
    var selectedTool by remember { mutableStateOf<String?>(null) }
    var transcript by remember { mutableStateOf("") }
    var translatedText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var player by remember { mutableStateOf<VideoView?>(null) }
    var musicFile by remember { mutableStateOf<File?>(null) }
    var logoFile by remember { mutableStateOf<File?>(null) }
    var blurEnabled by remember { mutableStateOf(false) }
    var musicVolume by remember { mutableFloatStateOf(0.25f) }
    var logoScale by remember { mutableFloatStateOf(0.20f) }
    var logoX by remember { mutableFloatStateOf(0.90f) }
    var logoY by remember { mutableFloatStateOf(0.90f) }
    var blurX by remember { mutableFloatStateOf(0.25f) }
    var blurY by remember { mutableFloatStateOf(0.25f) }
    var blurWidth by remember { mutableFloatStateOf(0.40f) }
    var blurHeight by remember { mutableFloatStateOf(0.30f) }
    var blurStrength by remember { mutableFloatStateOf(10f) }

    var pendingGallerySave by remember { mutableStateOf<(() -> Unit)?>(null) }
    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pendingAction = pendingGallerySave
        pendingGallerySave = null
        if (granted) {
            pendingAction?.invoke()
        } else {
            status = "Cần cấp quyền lưu trữ để lưu video trên Android 8–9."
        }
    }
    fun withGalleryPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingGallerySave = action
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            action()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            scope.launch {
                busy = true
                status = "Đang nhập video…"
                try {
                    runCatching {
                        val file = withContext(Dispatchers.IO) {
                            copyDocumentToCache(context, uri, "muchi-editor-source.mp4", "Không đọc được video đã chọn.")
                        }
                        sourceFile = file
                        videoUri = uri
                        durationMs = 0
                        videoAspectRatio = 16f / 9f
                        previewFullscreen = false
                        positionMs = 0
                        playing = false
                        playerPrepared = false
                        transcript = ""
                        translatedText = ""
                        status = "Đã nhập video mới. Phụ đề cũ đã được xóa để tránh dùng nhầm."
                    }.onFailure { status = it.message ?: "Không thể nhập video." }
                } finally {
                    busy = false
                }
            }
        }
    }

    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            status = "Đang nhập nhạc nền…"
            try {
                runCatching {
                    val file = withContext(Dispatchers.IO) {
                        copyDocumentToCache(context, uri, "muchi-editor-music", "Không đọc được tệp nhạc.")
                    }
                    musicFile = file
                    status = "Đã chọn nhạc nền."
                }.onFailure { status = it.message ?: "Không thể mở nhạc nền." }
            } finally {
                busy = false
            }
        }
    }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            status = "Đang nhập phụ đề…"
            try {
                runCatching {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("Không đọc được tệp phụ đề.")
                    }
                    require(text.isNotBlank()) { "Tệp phụ đề đang trống." }
                    require(text.length <= 500_000) { "Tệp phụ đề quá lớn." }
                    translatedText = text.trim()
                    status = "Đã nhập phụ đề. Kiểm tra mốc thời gian trước khi xuất."
                }.onFailure { status = it.message ?: "Không thể nhập phụ đề." }
            } finally {
                busy = false
            }
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            status = "Đang nhập logo…"
            try {
                runCatching {
                    val file = withContext(Dispatchers.IO) {
                        copyDocumentToCache(context, uri, "muchi-editor-logo", "Không đọc được ảnh logo.")
                    }
                    logoFile = file
                    status = "Đã chọn logo."
                }.onFailure { status = it.message ?: "Không thể mở logo." }
            } finally {
                busy = false
            }
        }
    }

    fun configureVideoView(view: VideoView, uri: Uri) {
        view.tag = uri
        view.setOnPreparedListener { mediaPlayer ->
            playerPrepared = true
            durationMs = mediaPlayer.duration.coerceAtLeast(0)
            if (mediaPlayer.videoWidth > 0 && mediaPlayer.videoHeight > 0) {
                videoAspectRatio = (mediaPlayer.videoWidth.toFloat() / mediaPlayer.videoHeight.toFloat())
                    .coerceIn(0.2f, 5f)
            }
            status = "Video đã sẵn sàng."
        }
        view.setOnCompletionListener {
            playing = false
            positionMs = durationMs
        }
        view.setOnErrorListener { _, _, _ ->
            playerPrepared = false
            playing = false
            status = "Không thể phát video này. Hãy thử chọn tệp MP4 hoặc định dạng được Android hỗ trợ."
            true
        }
        view.setVideoURI(uri)
    }

    DisposableEffect(player) {
        val activePlayer = player
        onDispose {
            runCatching { activePlayer?.stopPlayback() }
        }
    }
    LaunchedEffect(player, videoUri) {
        val view = player ?: return@LaunchedEffect
        while (videoUri != null) {
            val playbackState = runCatching {
                if (view.isPlaying) view.currentPosition.coerceAtLeast(0) else null
            }.getOrNull()
            if (playbackState != null) positionMs = playbackState
            delay(250)
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF090909))) {
        if (!previewFullscreen) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Quay lại", tint = Color.White) }
                OutlinedButton(onClick = { picker.launch(arrayOf("video/*")) }, enabled = !busy) {
                    Text(if (videoUri == null) "＋ Tạo mới" else "Đổi video")
                }
                Button(onClick = { selectedTool = "Xuất video" }, enabled = sourceFile != null && !busy) { Text("Xuất") }
                TextButton(onClick = { previewFullscreen = true }) {
                    Text("Toàn màn hình", color = Color.White)
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
            if (videoUri == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Icon(Icons.Filled.FastForward, null, tint = Color.Gray)
                    Button(onClick = { picker.launch(arrayOf("video/*")) }, enabled = !busy) { Text("Nhập video") }
                    if (busy) CircularProgressIndicator()
                }
            } else {
                // Capture the delegated state value once; Compose state properties
                // cannot be smart-cast reliably inside AndroidView callbacks.
                val activeVideoUri = videoUri ?: return@Column
                AndroidView(
                    factory = { ctx -> VideoView(ctx).also { view ->
                        player = view
                        playerPrepared = false
                        configureVideoView(view, activeVideoUri)
                    } },
                    update = { view ->
                        if (view.tag != activeVideoUri) {
                            view.stopPlayback()
                            durationMs = 0
                            positionMs = 0
                            playing = false
                            playerPrepared = false
                            configureVideoView(view, activeVideoUri)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(videoAspectRatio, matchHeightConstraintsFirst = true)
                )
            }
            if (previewFullscreen) {
                TextButton(
                    onClick = { previewFullscreen = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                ) {
                    Text("Thu nhỏ ✕", color = Color.White)
                }
            }
        }

        if (!previewFullscreen) Column(Modifier.fillMaxWidth().background(Color(0xFF101010)).padding(horizontal = 14.dp, vertical = 5.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs) + " / " + formatTime(durationMs), color = Color.White)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(enabled = videoUri != null && playerPrepared, onClick = {
                        val view = player ?: return@IconButton
                        runCatching {
                            if (view.isPlaying) {
                                view.pause()
                                playing = false
                            } else {
                                view.start()
                                playing = true
                            }
                        }.onFailure {
                            playing = false
                            status = "Trình phát chưa sẵn sàng. Hãy đợi video tải xong rồi thử lại."
                        }
                    }) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Phát hoặc tạm dừng", tint = Color.White) }
                    IconButton(enabled = playerPrepared && durationMs > 0, onClick = {
                        runCatching { player?.seekTo((positionMs - 5000).coerceAtLeast(0)) }
                    }) {
                        Icon(Icons.Filled.Undo, "Lùi 5 giây", tint = Color.LightGray)
                    }
                    IconButton(enabled = playerPrepared && durationMs > 0, onClick = {
                        runCatching { player?.seekTo((positionMs + 5000).coerceAtMost(durationMs)) }
                    }) {
                        Icon(Icons.Filled.Redo, "Tiến 5 giây", tint = Color.LightGray)
                    }
                    Text("CC", color = Color.White)
                }
            }
            Slider(
                value = if (durationMs > 0) positionMs.coerceIn(0, durationMs).toFloat() else 0f,
                onValueChange = { positionMs = it.toInt(); player?.seekTo(it.toInt()) },
                valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                enabled = playerPrepared && durationMs > 0
            )
        }

        if (!previewFullscreen) Column(Modifier.fillMaxWidth().height(180.dp).background(Color(0xFF171717)).padding(12.dp)) {
            Text("DÒNG THỜI GIAN", color = Color.LightGray, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(10.dp))
            Surface(Modifier.fillMaxWidth().weight(1f), color = Color(0xFF242424), shape = RoundedCornerShape(8.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (sourceFile == null) "Chưa có video" else "Video · " + formatTime(durationMs), color = Color.White)
                    Text(if (translatedText.isBlank()) "Lớp phụ đề: chưa tạo" else "Lớp phụ đề: đã có bản dịch", color = Color.LightGray)
                    Text(status.ifBlank { "Chọn công cụ bên dưới để bắt đầu." }, color = Color(0xFF9BCDF2), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (!previewFullscreen) Row(Modifier.fillMaxWidth().background(Color(0xFF111111)).padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            editorTools.forEach { tool ->
                TextButton(onClick = {
                    when (tool) {
                        "Nhạc nền" -> selectedTool = "Nhạc nền"
                        "Logo" -> selectedTool = "Logo"
                        "Làm mờ" -> selectedTool = "Làm mờ"
                        else -> selectedTool = tool
                    }
                }, enabled = sourceFile != null && !busy) {
                    Text(when (tool) {
                        "Nhạc nền" -> if (musicFile != null) "Nhạc ✓" else tool
                        "Logo" -> if (logoFile != null) "Logo ✓" else tool
                        "Làm mờ" -> if (blurEnabled) "Làm mờ ✓" else tool
                        else -> tool
                    }, color = if (sourceFile != null) Color.White else Color.Gray, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    selectedTool?.let { tool ->
        AlertDialog(
            onDismissRequest = { if (!busy) selectedTool = null },
            title = { Text(tool) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (busy) CircularProgressIndicator()
                    Text(when (tool) {
                        "Phụ đề" -> "Nhận diện lời nói bằng Gemini và dịch sang tiếng Việt bằng DeepSeek, dùng API key đã lưu trong MuChi."
                        "Thuyết minh" -> "Tạo giọng đọc tiếng Việt từ bản dịch rồi ghép vào video bằng FFmpeg của MuChi."
                        "Xuất video" -> "Xuất video cùng các tuỳ chọn nhạc nền, logo và làm mờ đã chọn."
                        "Nhạc nền" -> "Chọn nhạc nền và điều chỉnh âm lượng so với âm thanh gốc."
                        "Logo" -> "Chọn ảnh logo, sau đó điều chỉnh kích thước và vị trí tương đối trên video."
                        "Làm mờ" -> "Bật làm mờ một vùng hình chữ nhật trong video. Kích thước và vị trí được tính theo tỷ lệ khung hình."
                        else -> "Các tuỳ chọn đã chọn sẽ được áp dụng khi xuất video."
                    })
                    if (tool == "Phụ đề") {
                        Text("Nội dung phụ đề (có thể chỉnh sửa trước khi xuất):", color = Color.White)
                        OutlinedTextField(
                            value = translatedText,
                            onValueChange = { translatedText = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 8,
                            placeholder = { Text("Bản dịch sẽ xuất hiện tại đây") }
                        )
                        OutlinedButton(
                            onClick = { subtitlePicker.launch(arrayOf("text/*", "application/x-subrip", "application/octet-stream")) },
                            enabled = !busy
                        ) { Text("Nhập phụ đề SRT có mốc thời gian") }
                        Text("AI tạo SRT theo từng đoạn âm thanh 15 giây. Mốc thời gian là cấp đoạn, không phải căn chỉnh chính xác từng từ. Có thể chỉnh sửa nội dung hoặc nhập SRT khác.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                    }
                    if (tool == "Nhạc nền") {
                        Text(if (musicFile == null) "Chưa chọn tệp nhạc" else "Đã chọn: ${musicFile?.name}", color = Color.White)
                        Text("Âm lượng nhạc: ${(musicVolume * 100).toInt()}%", color = Color.White)
                        Slider(value = musicVolume, onValueChange = { musicVolume = it }, valueRange = 0f..1f)
                        OutlinedButton(onClick = { musicPicker.launch(arrayOf("audio/*")) }, enabled = !busy) { Text("Chọn tệp nhạc") }
                    }
                    if (tool == "Logo") {
                        Text(if (logoFile == null) "Chưa chọn ảnh logo" else "Đã chọn: ${logoFile?.name}", color = Color.White)
                        OutlinedButton(onClick = { logoPicker.launch(arrayOf("image/*")) }, enabled = !busy) { Text("Chọn ảnh logo") }
                        Text("Kích thước: ${(logoScale * 100).toInt()}% chiều rộng video", color = Color.White)
                        Slider(value = logoScale, onValueChange = { logoScale = it }, valueRange = 0.10f..0.50f)
                        Text("Vị trí ngang: ${(logoX * 100).toInt()}%", color = Color.White)
                        Slider(value = logoX, onValueChange = { logoX = it }, valueRange = 0f..1f)
                        Text("Vị trí dọc: ${(logoY * 100).toInt()}%", color = Color.White)
                        Slider(value = logoY, onValueChange = { logoY = it }, valueRange = 0f..1f)
                    }
                    if (tool == "Làm mờ") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Trạng thái: ${if (blurEnabled) "Đang bật" else "Đang tắt"}", color = Color.White, modifier = Modifier.weight(1f))
                            Switch(checked = blurEnabled, onCheckedChange = { enabled ->
                                blurEnabled = enabled
                                status = if (enabled) "Đã bật làm mờ vùng được chọn." else "Đã tắt làm mờ vùng."
                            })
                        }
                        Text("Vị trí ngang: ${(blurX * 100).toInt()}%", color = Color.White)
                        Slider(value = blurX, onValueChange = { blurX = it }, valueRange = 0f..1f)
                        Text("Vị trí dọc: ${(blurY * 100).toInt()}%", color = Color.White)
                        Slider(value = blurY, onValueChange = { blurY = it }, valueRange = 0f..1f)
                        Text("Chiều rộng vùng: ${(blurWidth * 100).toInt()}%", color = Color.White)
                        Slider(value = blurWidth, onValueChange = { blurWidth = it }, valueRange = 0.10f..0.90f)
                        Text("Chiều cao vùng: ${(blurHeight * 100).toInt()}%", color = Color.White)
                        Slider(value = blurHeight, onValueChange = { blurHeight = it }, valueRange = 0.10f..0.90f)
                        Text("Độ mạnh: ${blurStrength.toInt()}", color = Color.White)
                        Slider(value = blurStrength, onValueChange = { blurStrength = it }, valueRange = 2f..20f)
                    }
                }
            },
            confirmButton = {
                when (tool) {
                    "Phụ đề" -> TextButton(enabled = !busy, onClick = {
                        val file = sourceFile ?: return@TextButton
                        val keys = vm.getSavedApiKeys()
                        scope.launch {
                            busy = true
                            try {
                                val gemini = keys["gemini"] ?: error("Chưa lưu Gemini API key. Vào Cài đặt → API.")
                                keys["deepseek"] ?: error("Chưa lưu DeepSeek API key. Vào Cài đặt → API.")
                                status = "Đang nhận diện lời nói bằng Gemini…"
                                status = "Đang nhận diện và tạo phụ đề có mốc thời gian…"
                                translatedText = processor.transcribeAndTranslateToSrt(file, gemini, keys)
                                transcript = translatedText
                                status = "Đã tạo phụ đề SRT theo từng đoạn âm thanh."
                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                status = error.message ?: "Xử lý phụ đề thất bại."
                            } finally {
                                busy = false
                                selectedTool = null
                            }
                        }
                    }) { Text("Nhận diện & dịch") }
                    "Thuyết minh" -> TextButton(enabled = !busy && translatedText.isNotBlank(), onClick = {
                        val file = sourceFile ?: return@TextButton
                        withGalleryPermission { scope.launch {
                            busy = true
                            val taskId = UUID.randomUUID().toString()
                            val voice = File(context.cacheDir, "muchi-editor-voice-$taskId.wav")
                            val output = File(context.cacheDir, "muchi-editor-dubbed-$taskId.mp4")
                            try {
                                status = "Đang tạo giọng đọc tiếng Việt…"
                                processor.synthesizeVietnamese(translatedText, voice)
                                status = "Đang ghép giọng đọc vào video…"
                                processor.mergeVideoAndVoice(file, voice, output)
                                withContext(Dispatchers.IO) { saveVideoToGallery(context, output) }
                                status = "Đã lưu video thuyết minh vào Movies/MuChi."
                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                status = error.message ?: "Tạo thuyết minh thất bại."
                            } finally {
                                voice.delete()
                                output.delete()
                                busy = false
                                selectedTool = null
                            }
                        } }
                    }) { Text("Tạo thuyết minh") }
                    "Nhạc nền" -> TextButton(onClick = { selectedTool = null }) { Text("Xong") }
                    "Xuất video" -> TextButton(enabled = !busy, onClick = {
                        val file = sourceFile ?: return@TextButton
                        withGalleryPermission { scope.launch {
                            busy = true
                            val output = File(
                                context.cacheDir,
                                "muchi-editor-export-" + UUID.randomUUID() + ".mp4"
                            )
                            try {
                                status = "Đang kết xuất video…"
                                EditorRenderProcessor.render(file, output, musicFile, logoFile, blurEnabled, musicVolume, translatedText, logoScale, logoX, logoY, blurX, blurY, blurWidth, blurHeight, blurStrength)
                                withContext(Dispatchers.IO) { saveVideoToGallery(context, output) }
                                status = "Đã xuất video vào Movies/MuChi."
                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                status = error.message ?: "Xuất video thất bại."
                            } finally {
                                output.delete()
                                busy = false
                                selectedTool = null
                            }
                        } }
                    }) { Text("Lưu video") }
                    else -> TextButton(onClick = { selectedTool = null }) { Text("Đóng") }
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { selectedTool = null }) { Text("Đóng") } }
        )
    }
}


private fun copyDocumentToCache(
    context: android.content.Context,
    uri: Uri,
    fileName: String,
    readError: String
): File {
    val target = File(context.cacheDir, fileName)
    val temporary = File(context.cacheDir, "$fileName.part")
    try {
        val copiedBytes = context.contentResolver.openInputStream(uri)?.use { input ->
            temporary.outputStream().buffered().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (count == 0) continue
                    val availableBytes = StatFs(context.cacheDir.absolutePath).availableBytes
                    require(availableBytes >= count.toLong()) {
                        "Không đủ dung lượng bộ nhớ để nhập tệp. Hãy giải phóng dung lượng rồi thử lại."
                    }
                    output.write(buffer, 0, count)
                    total += count
                }
                total
            }
        } ?: error(readError)
        require(copiedBytes > 0L && temporary.isFile && temporary.length() == copiedBytes) {
            "Tệp đã chọn rỗng hoặc được sao chép chưa đầy đủ."
        }
        runCatching {
            Files.move(
                temporary.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        }.recoverCatching {
            Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }.getOrThrow()
        return target
    } catch (error: Exception) {
        temporary.delete()
        throw error
    }
}

private fun saveVideoToGallery(context: android.content.Context, source: File) {
    require(source.isFile && source.length() > 0L) { "Không có tệp video để xuất." }
    val expectedBytes = source.length()
    val displayName = "MuChi_" + System.currentTimeMillis() + ".mp4"
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/MuChi")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        } else {
            // Android 8–9 không hỗ trợ RELATIVE_PATH; chỉ định thư mục Movies/MuChi.
            val movieDirectory = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "MuChi"
            )
            require((movieDirectory.isDirectory || movieDirectory.mkdirs()) && movieDirectory.canWrite()) {
                "Không thể tạo thư mục Movies/MuChi. Hãy kiểm tra quyền lưu trữ và dung lượng."
            }
            put(MediaStore.Video.Media.DATA, File(movieDirectory, displayName).absolutePath)
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        ?: error("Không tạo được tệp trong thư viện video.")
    try {
        val copiedBytes = resolver.openOutputStream(uri, "w")?.use { output ->
            source.inputStream().buffered().use { input -> input.copyTo(output) }
        } ?: error("Không ghi được video vào thư viện.")
        require(copiedBytes == expectedBytes && source.length() == expectedBytes) {
            "Video được sao chép chưa đầy đủ. Hãy thử xuất lại."
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val updatedRows = resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) },
                null,
                null
            )
            require(updatedRows > 0) { "Không thể hoàn tất lưu video vào thư viện." }
        }
    } catch (error: Exception) {
        runCatching { resolver.delete(uri, null, null) }
        throw error
    }
}

private fun formatTime(milliseconds: Int): String {
    val seconds = (milliseconds / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}
