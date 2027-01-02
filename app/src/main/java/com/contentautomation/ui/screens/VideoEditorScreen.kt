package com.contentautomation.ui.screens

import android.content.ContentValues
import android.net.Uri
import android.os.Build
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
import com.contentautomation.ui.LunoText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.contentautomation.data.db.AppDatabase
import com.contentautomation.data.db.entity.EditorProjectSession
import com.contentautomation.ui.MainViewModel
import com.contentautomation.video.PipelineMediaProcessor
import com.contentautomation.video.EditorSpeechLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private val editorTools = listOf("Phụ đề", "Thuyết minh", "Nhạc nền", "Làm mờ", "Logo")

@Composable
fun VideoEditorScreen(vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val processor = remember(context) { PipelineMediaProcessor(context.applicationContext) }
    val editorSessionDao = remember(context) { AppDatabase.get(context).editorProjectSessionDao() }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var sourceFile by remember { mutableStateOf<File?>(null) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var selectedTool by remember { mutableStateOf<String?>(null) }
    var transcript by remember { mutableStateOf("") }
    var translatedText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var player by remember { mutableStateOf<VideoView?>(null) }
    var musicFile by remember { mutableStateOf<File?>(null) }
    var logoFile by remember { mutableStateOf<File?>(null) }
    var voiceoverFile by remember { mutableStateOf<File?>(null) }
    var voiceLanguage by remember { mutableStateOf(EditorSpeechLanguage.VIETNAMESE) }
    var blurEnabled by remember { mutableStateOf(false) }
    var restoringSession by remember { mutableStateOf(true) }

    suspend fun persistEditorSession(
        uri: Uri? = videoUri,
        duration: Int = durationMs,
        sourceText: String = transcript,
        translated: String = translatedText,
        voiceUri: String? = voiceoverFile?.absolutePath
    ) {
        editorSessionDao.save(
            EditorProjectSession(
                videoUri = uri?.toString(),
                durationMs = duration.toLong().coerceAtLeast(0L),
                transcript = sourceText,
                translatedText = translated,
                voiceoverUri = voiceUri,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    LaunchedEffect(Unit) {
        cleanupAbandonedEditorExports(context)
        runCatching { editorSessionDao.getActive() }
            .onSuccess { saved ->
                if (saved?.videoUri != null) {
                    val savedUri = Uri.parse(saved.videoUri)
                    val restoredFile = File(context.filesDir, "luno-editor-source.mp4")
                    val legacyCacheFile = File(context.cacheDir, "luno-editor-source.mp4")
                    val stagedFile = File(context.filesDir, "luno-editor-source-restore.tmp")

                    val restoredFromUri = runCatching {
                        if (savedUri.scheme == "file") {
                            val persistedFile = savedUri.path?.let(::File)
                            require(persistedFile?.exists() == true && persistedFile.length() > 0L) {
                                "Tệp video nội bộ của phiên trước không còn tồn tại."
                            }
                            if (persistedFile!!.canonicalFile != restoredFile.canonicalFile) {
                                persistedFile.copyTo(stagedFile, overwrite = true)
                                stagedFile.renameTo(restoredFile) || run {
                                    stagedFile.copyTo(restoredFile, overwrite = true)
                                    stagedFile.delete()
                                    true
                                }
                            }
                        } else {
                            stagedFile.delete()
                            context.contentResolver.openInputStream(savedUri)?.use { input ->
                                stagedFile.outputStream().use { output -> input.copyTo(output) }
                            } ?: error("Không còn quyền đọc URI video đã lưu.")
                            require(stagedFile.exists() && stagedFile.length() > 0L) {
                                "Video từ URI đã lưu bị rỗng."
                            }
                            stagedFile.renameTo(restoredFile) || run {
                                stagedFile.copyTo(restoredFile, overwrite = true)
                                stagedFile.delete()
                                true
                            }
                        }
                        require(restoredFile.exists() && restoredFile.length() > 0L) {
                            "Không thể khôi phục bản video nội bộ."
                        }
                        true
                    }.getOrDefault(false)

                    if (!restoredFromUri && !restoredFile.exists() && legacyCacheFile.exists() && legacyCacheFile.length() > 0L) {
                        legacyCacheFile.copyTo(restoredFile, overwrite = true)
                    }

                    if (restoredFile.exists() && restoredFile.length() > 0L) {
                        val localUri = Uri.fromFile(restoredFile)
                        videoUri = localUri
                        sourceFile = restoredFile
                        durationMs = saved.durationMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                        transcript = saved.transcript
                        translatedText = saved.translatedText
                        voiceoverFile = saved.voiceoverUri?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
                        val activeVoiceFile = voiceoverFile
                        val needsSessionRepair = localUri.toString() != saved.videoUri ||
                            (saved.voiceoverUri != null && activeVoiceFile == null)
                        val sessionSaved = if (needsSessionRepair) {
                            runCatching {
                                persistEditorSession(
                                    uri = localUri,
                                    duration = saved.durationMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                                    sourceText = saved.transcript,
                                    translated = saved.translatedText,
                                    voiceUri = activeVoiceFile?.absolutePath
                                )
                            }.isSuccess
                        } else true
                        if (!sessionSaved) {
                            status = "Đã khôi phục video nhưng không thể cập nhật bản ghi phiên. Giữ nguyên các tệp dự phòng."
                            return@onSuccess
                        }
                        // Room now points to the restored durable source. Only
                        // after that commit may abandoned source/voice files go.
                        context.filesDir.listFiles()
                            ?.filter {
                                it.name.startsWith("luno-editor-source-") &&
                                    it.extension == "mp4" &&
                                    it.canonicalFile != restoredFile.canonicalFile
                            }
                            ?.forEach { it.delete() }
                        context.filesDir.listFiles()
                            ?.filter {
                                it.name.startsWith("luno-editor-voice-") &&
                                    it.extension == "wav" &&
                                    it.canonicalFile != activeVoiceFile?.canonicalFile
                            }
                            ?.forEach { it.delete() }
                        status = if (restoredFromUri) {
                            "Đã khôi phục phiên chỉnh sửa trước."
                        } else {
                            "Đã khôi phục video từ bản sao nội bộ của phiên trước."
                        }
                    } else {
                        status = "Không thể khôi phục video cũ. Hãy nhập lại video."
                    }
                    stagedFile.delete()
                }
            }
            .onFailure { status = it.message ?: "Không thể đọc phiên chỉnh sửa đã lưu." }
        restoringSession = false
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            scope.launch {
                busy = true
                status = "Đang nhập video…"
                runCatching {
                    // Stage the import first. A failed read must not truncate the
                    // currently active source file or damage the previous session.
                    val stagedFile = File(context.filesDir, "luno-editor-source-import.tmp")
                    stagedFile.delete()
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        stagedFile.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("Không đọc được video đã chọn.")
                    require(stagedFile.exists() && stagedFile.length() > 0L) {
                        "Tệp video rỗng hoặc không thể đọc."
                    }

                    // Each imported source gets an immutable path. The previous
                    // session remains intact until the new Room record is committed.
                    val file = File(
                        context.filesDir,
                        "luno-editor-source-${java.util.UUID.randomUUID()}.mp4"
                    )
                    if (!stagedFile.renameTo(file)) {
                        stagedFile.copyTo(file, overwrite = false)
                        stagedFile.delete()
                    }
                    require(file.exists() && file.length() > 0L) {
                        "Không thể hoàn tất việc lưu video vào bộ nhớ nội bộ."
                    }

                    val localSourceUri = Uri.fromFile(file)
                    try {
                        // Commit metadata first. If the process dies before this
                        // succeeds, the previous session and source remain usable.
                        persistEditorSession(
                            uri = localSourceUri,
                            duration = 0,
                            sourceText = "",
                            translated = "",
                            voiceUri = null
                        )
                    } catch (error: Exception) {
                        file.delete()
                        throw error
                    }

                    player?.stopPlayback()
                    player = null
                    playing = false
                    val previousSource = sourceFile
                    val previousVoiceover = voiceoverFile
                    sourceFile = file
                    videoUri = localSourceUri
                    durationMs = 0
                    positionMs = 0
                    transcript = ""
                    translatedText = ""
                    voiceoverFile = null
                    musicFile = null
                    logoFile = null
                    blurEnabled = false

                    // Delete prior-session files only after the new database
                    // record is durable. Shared models and gallery exports remain.
                    previousSource?.takeIf {
                        it.parentFile?.canonicalFile == context.filesDir.canonicalFile && it != file
                    }?.delete()
                    previousVoiceover?.takeIf {
                        it.parentFile?.canonicalFile == context.filesDir.canonicalFile ||
                            it.parentFile?.canonicalFile == context.cacheDir.canonicalFile
                    }?.delete()
                    listOf(
                        "muchi-editor-voice.wav",
                        "muchi-editor-dubbed.mp4",
                        "muchi-editor-export.mp4",
                        "muchi-editor-music",
                        "muchi-editor-logo"
                    ).forEach { File(context.cacheDir, it).delete() }
                    status = "Đã thay video và tạo phiên chỉnh sửa mới."
                }.onFailure { status = it.message ?: "Không thể nhập video." }
                busy = false
            }
        }
    }

    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val file = File(context.cacheDir, "muchi-editor-music")
                context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
                    ?: error("Không đọc được tệp nhạc.")
                require(file.length() > 0L) { "Tệp nhạc rỗng." }
                musicFile = file
                status = "Đã chọn nhạc nền."
            }.onFailure { status = it.message ?: "Không thể mở nhạc nền." }
        }
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val file = File(context.cacheDir, "muchi-editor-logo")
                context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
                    ?: error("Không đọc được ảnh logo.")
                require(file.length() > 0L) { "Tệp logo rỗng." }
                logoFile = file
                status = "Đã chọn logo."
            }.onFailure { status = it.message ?: "Không thể mở logo." }
        }
    }

    DisposableEffect(Unit) { onDispose { player?.stopPlayback() } }
    LaunchedEffect(player, videoUri) {
        val view = player ?: return@LaunchedEffect
        while (videoUri != null) {
            if (view.isPlaying) positionMs = view.currentPosition.coerceAtLeast(0)
            delay(250)
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFFF2F2F7))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onBack, enabled = !busy && !restoringSession) { Icon(Icons.Filled.ArrowBack, "Quay lại", tint = Color.White) }
            OutlinedButton(onClick = { picker.launch(arrayOf("video/*")) }, enabled = !busy && !restoringSession) {
                Text(if (videoUri == null) "＋ Nhập video" else "Đổi video")
            }
            Button(onClick = { selectedTool = "Xuất video" }, enabled = sourceFile != null && !busy) { Text("Xuất") }
        }

        Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
            if (videoUri == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Icon(Icons.Filled.FastForward, null, tint = Color.Gray)
                    Button(onClick = { picker.launch(arrayOf("video/*")) }, enabled = !busy) { Text("Nhập video") }
                    if (busy) CircularProgressIndicator()
                }
            } else {
                AndroidView(
                    factory = { ctx -> VideoView(ctx).also { view ->
                        player = view
                        view.setVideoURI(videoUri)
                        view.setOnPreparedListener {
                            durationMs = it.duration.coerceAtLeast(0)
                            scope.launch { persistEditorSession(duration = durationMs) }
                        }
                        view.setOnCompletionListener { playing = false; positionMs = durationMs }
                    } },
                    update = { view ->
                        if (view.tag != videoUri) {
                            view.tag = videoUri
                            view.setVideoURI(videoUri)
                            view.setOnPreparedListener {
                                durationMs = it.duration.coerceAtLeast(0)
                                scope.launch { persistEditorSession(duration = durationMs) }
                            }
                            view.setOnCompletionListener { playing = false; positionMs = durationMs }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(Modifier.fillMaxWidth().background(Color(0xFF101010)).padding(horizontal = 14.dp, vertical = 5.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs) + " / " + formatTime(durationMs), color = Color.White)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(enabled = videoUri != null, onClick = {
                        val view = player ?: return@IconButton
                        if (view.isPlaying) { view.pause(); playing = false } else { view.start(); playing = true }
                    }) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Phát hoặc tạm dừng", tint = Color.White) }
                    IconButton(enabled = videoUri != null, onClick = { player?.seekTo((positionMs - 5000).coerceAtLeast(0)) }) {
                        Icon(Icons.Filled.Undo, "Lùi 5 giây", tint = Color.LightGray)
                    }
                    IconButton(enabled = videoUri != null, onClick = { player?.seekTo((positionMs + 5000).coerceAtMost(durationMs)) }) {
                        Icon(Icons.Filled.Redo, "Tiến 5 giây", tint = Color.LightGray)
                    }
                    Text("CC", color = Color.White)
                }
            }
            Slider(
                value = if (durationMs > 0) positionMs.coerceIn(0, durationMs).toFloat() else 0f,
                onValueChange = { positionMs = it.toInt(); player?.seekTo(it.toInt()) },
                valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                enabled = durationMs > 0
            )
        }

        Column(Modifier.fillMaxWidth().height(180.dp).background(Color(0xFF171717)).padding(12.dp)) {
            Text("DÒNG THỜI GIAN", color = Color.LightGray, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(10.dp))
            Surface(Modifier.fillMaxWidth().weight(1f), color = Color(0xFF242424), shape = RoundedCornerShape(8.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (sourceFile == null) "Chưa có video" else "Video · " + formatTime(durationMs), color = Color.White)
                    Text(if (translatedText.isBlank()) "Lớp phụ đề: chưa tạo" else "Lớp phụ đề: đã có bản dịch", color = Color.LightGray)
                    Text(status.ifBlank { if (restoringSession) "Đang khôi phục phiên chỉnh sửa…" else "Chọn công cụ bên dưới để bắt đầu." }, color = Color(0xFF9BCDF2), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Row(Modifier.fillMaxWidth().background(Color(0xFF111111)).padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            editorTools.forEach { tool ->
                TextButton(onClick = {
                    when (tool) {
                        "Nhạc nền" -> musicPicker.launch(arrayOf("audio/*"))
                        "Logo" -> logoPicker.launch(arrayOf("image/*"))
                        "Làm mờ" -> {
                            blurEnabled = !blurEnabled
                            status = if (blurEnabled) "Đã bật làm mờ toàn khung hình." else "Đã tắt làm mờ."
                        }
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
                        "Phụ đề" -> "Nhận diện lời nói bằng Whisper ngoại tuyến (nếu đã tải model) hoặc Gemini trực tuyến; bản dịch sang tiếng Việt dùng Gemini."
                        "Thuyết minh" -> "Chọn giọng tiếng Việt để đọc bản dịch hoặc tiếng Trung giản thể để đọc lời thoại gốc, sau đó ghép vào video."
                        "Xuất video" -> "Xuất video cùng các tuỳ chọn nhạc nền, logo và làm mờ đã chọn."
                        else -> "Chọn tệp nhạc hoặc logo từ điện thoại. Các tuỳ chọn đã chọn sẽ được áp dụng khi xuất video."
                    })
                    if (tool == "Thuyết minh") {
                        Text("Ngôn ngữ giọng đọc", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = voiceLanguage == EditorSpeechLanguage.VIETNAMESE,
                                onClick = { voiceLanguage = EditorSpeechLanguage.VIETNAMESE },
                                label = { Text("Tiếng Việt") }
                            )
                            FilterChip(
                                selected = voiceLanguage == EditorSpeechLanguage.CHINESE_SIMPLIFIED,
                                onClick = { voiceLanguage = EditorSpeechLanguage.CHINESE_SIMPLIFIED },
                                label = { Text("中文") }
                            )
                        }
                        Text(
                            if (voiceLanguage == EditorSpeechLanguage.VIETNAMESE) {
                                if (translatedText.isBlank()) "Cần tạo bản dịch tiếng Việt trước." else translatedText
                            } else {
                                if (transcript.isBlank()) "Cần nhận diện lời thoại gốc trước." else transcript
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 5
                        )
                    }
                    if (tool == "Phụ đề" && translatedText.isNotBlank()) Text("Bản dịch: " + translatedText)
                }
            },
            confirmButton = {
                when (tool) {
                    "Phụ đề" -> TextButton(enabled = !busy, onClick = {
                        val file = sourceFile ?: return@TextButton
                        val keys = vm.getSavedApiKeys()
                        scope.launch {
                            busy = true
                            runCatching {
                                val gemini = keys["gemini"] ?: error("Chưa lưu Gemini API key. Vào Cài đặt → API.")
                                status = "Đang nhận diện lời nói bằng Whisper ngoại tuyến hoặc Gemini trực tuyến…"
                                val recognizedText = processor.transcribeChinese(file, gemini)
                                val previousVoiceover = voiceoverFile
                                // Commit recognition immediately. A failed or
                                // interrupted translation must not leave the old
                                // translation/voiceover attached to new subtitles.
                                persistEditorSession(
                                    sourceText = recognizedText,
                                    translated = "",
                                    voiceUri = null
                                )
                                transcript = recognizedText
                                translatedText = ""
                                voiceoverFile = null
                                previousVoiceover?.takeIf {
                                    it.parentFile?.canonicalFile == context.filesDir.canonicalFile ||
                                        it.parentFile?.canonicalFile == context.cacheDir.canonicalFile
                                }?.delete()

                                status = "Đang dịch sang tiếng Việt bằng Gemini…"
                                val translated = processor.translateToVietnamese(recognizedText, keys)
                                persistEditorSession(
                                    sourceText = recognizedText,
                                    translated = translated,
                                    voiceUri = null
                                )
                                translatedText = translated
                                status = "Đã nhận diện và dịch nội dung."
                            }.onFailure { status = it.message ?: "Xử lý phụ đề thất bại." }
                            busy = false
                            selectedTool = null
                        }
                    }) { Text("Nhận diện & dịch") }
                    "Thuyết minh" -> TextButton(enabled = !busy && (if (voiceLanguage == EditorSpeechLanguage.VIETNAMESE) translatedText.isNotBlank() else transcript.isNotBlank()), onClick = {
                        val file = sourceFile ?: return@TextButton
                        val narrationText = if (voiceLanguage == EditorSpeechLanguage.VIETNAMESE) {
                            translatedText
                        } else {
                            transcript
                        }
                        val selectedLanguage = voiceLanguage
                        scope.launch {
                            busy = true
                            runCatching {
                                status = "Đang tạo giọng đọc ${selectedLanguage.displayName}…"
                                // Generate to a unique durable file so a failed
                                // TTS run cannot overwrite the previous session audio.
                                val voice = File(
                                    context.filesDir,
                                    "luno-editor-voice-${java.util.UUID.randomUUID()}.wav"
                                )
                                processor.synthesize(narrationText, voice, selectedLanguage)
                                val previousVoiceover = voiceoverFile
                                try {
                                    persistEditorSession(voiceUri = voice.absolutePath)
                                } catch (error: Exception) {
                                    voice.delete()
                                    throw error
                                }
                                voiceoverFile = voice
                                previousVoiceover?.takeIf {
                                    it.parentFile?.canonicalFile == context.filesDir.canonicalFile ||
                                        it.parentFile?.canonicalFile == context.cacheDir.canonicalFile
                                }?.delete()
                                val output = File(context.cacheDir, "muchi-editor-dubbed.mp4")
                                status = "Đang ghép giọng đọc vào video…"
                                processor.mergeVideoAndVoice(file, voice, output)
                                saveVideoToGallery(context, output)
                                status = "Đã lưu video thuyết minh ${selectedLanguage.displayName} vào Movies/MuChi."
                            }.onFailure { status = it.message ?: "Tạo thuyết minh thất bại." }
                            busy = false
                            selectedTool = null
                        }
                    }) { Text("Tạo thuyết minh") }
                    "Xuất video" -> TextButton(enabled = !busy, onClick = {
                        val file = sourceFile ?: return@TextButton
                        scope.launch {
                            busy = true
                            runCatching {
                            val output = File(
                                context.cacheDir,
                                "luno-editor-export-${java.util.UUID.randomUUID()}.mp4"
                            )
                            status = "Đang kết xuất video…"
                            try {
                                EditorRenderProcessor.render(file, output, musicFile, logoFile, blurEnabled)
                                saveVideoToGallery(context, output)
                                status = "Đã xuất video vào Movies/MuChi."
                            } finally {
                                // The gallery owns the completed export. The
                                // intermediate render is disposable in all cases.
                                output.delete()
                            }
                        }
                                .onFailure { status = it.message ?: "Xuất video thất bại." }
                            busy = false
                            selectedTool = null
                        }
                    }) { Text("Lưu video") }
                    else -> TextButton(onClick = { selectedTool = null }) { Text("Đóng") }
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { selectedTool = null }) { Text("Đóng") } }
        )
    }
}

private fun cleanupAbandonedEditorExports(context: android.content.Context) {
    // A force-stop can leave a partial render in cache. It is never a final
    // gallery export, so remove only our uniquely named intermediate files.
    context.cacheDir.listFiles()
        ?.filter { it.name.startsWith("luno-editor-export-") && it.extension == "mp4" }
        ?.forEach { it.delete() }

    // Android 10+ keeps interrupted MediaStore writes pending and invisible.
    // Remove only pending rows created with this editor's unique filename prefix.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            val resolver = context.contentResolver
            val projection = arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME)
            val selection = "${MediaStore.MediaColumns.IS_PENDING} = 1 AND ${MediaStore.Video.Media.DISPLAY_NAME} GLOB ?"
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                arrayOf("LUNO_Editor_*.mp4"),
                null
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val item = Uri.withAppendedPath(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id.toString())
                    resolver.delete(item, null, null)
                }
            }
        }
    }
}

private fun saveVideoToGallery(context: android.content.Context, source: File) {
    require(source.exists() && source.length() > 0L) { "Không có tệp video để xuất." }
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, "LUNO_Editor_" + System.currentTimeMillis() + ".mp4")
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/MuChi")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        ?: error("Không tạo được tệp trong thư viện video.")
    try {
        resolver.openOutputStream(uri, "w")?.use { output -> source.inputStream().use { input -> input.copyTo(output) } }
            ?: error("Không ghi được video vào thư viện.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
        }
    } catch (error: Exception) {
        resolver.delete(uri, null, null)
        throw error
    }
}

private fun formatTime(milliseconds: Int): String {
    val seconds = (milliseconds / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}
