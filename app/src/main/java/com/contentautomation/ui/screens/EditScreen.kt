package com.contentautomation.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.contentautomation.ui.components.GText as BaseGText
import com.contentautomation.videoeditor.domain.SrtCodec
import com.contentautomation.videoeditor.domain.SubtitleCue
import com.contentautomation.videoeditor.engine.AndroidDeviceResourceMonitor
import com.contentautomation.videoeditor.engine.AiSubtitleTranslator
import com.contentautomation.videoeditor.engine.AndroidTextToSpeechDubbingEngine
import com.contentautomation.videoeditor.engine.FfmpegDubbingExporter
import com.contentautomation.ui.MainViewModel
import com.contentautomation.videoeditor.engine.MlKitVideoTextRecognizer
import com.contentautomation.videoeditor.engine.PaddleOcrModelManager
import com.contentautomation.videoeditor.engine.PaddleVideoTextRecognizer
import com.contentautomation.videoeditor.engine.SherpaOnnxChineseModelManager
import com.contentautomation.videoeditor.engine.SherpaOnnxVideoSpeechRecognizer
import com.contentautomation.videoeditor.domain.ProcessingProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val EditInk = Color(0xFFF3F4F6)
private val EditMuted = Color(0xFF9CA3AF)
private val EditBorder = Color(0xFF2A2F3A)
private val EditSurface = Color(0xFF14161A)
private val StudioBg = Color(0xFF0B0C0E)
private val StudioPanel = Color(0xFF1A1D23)
private val StudioCyan = Color(0xFF18D2D8)

@Composable
private fun GText(
    text: String,
    size: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Normal,
    color: Color = EditInk,
    align: androidx.compose.ui.text.style.TextAlign? = null
) {
    BaseGText(text, size, modifier, weight, color, align)
}

@OptIn(UnstableApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    vm: MainViewModel,
    selectedVideoName: String?,
    selectedVideoUri: Uri?,
    onImportVideo: () -> Unit
) {
    val context = LocalContext.current
    val subtitles = remember { mutableStateListOf<SubtitleCue>() }
    var sourceLanguage by remember { mutableStateOf("Tự động nhận diện") }
    var targetLanguage by remember { mutableStateOf("Tiếng Việt") }
    var subtitleDraft by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("Chọn video để bắt đầu dự án.") }
    var activeTool by remember { mutableStateOf("AI") }
    var showToolSheet by remember { mutableStateOf(false) }
    var recognitionMode by remember { mutableStateOf("OCR") }
    var playbackPositionMs by remember { mutableStateOf(0L) }
    var videoDurationMs by remember { mutableStateOf(0L) }
    var videoAspectRatio by remember { mutableStateOf(16f / 9f) }
    var previewIsPlaying by remember { mutableStateOf(false) }
    var subtitleDisplayMode by remember { mutableStateOf("Dịch VI") }
    var selectedSubtitleId by remember { mutableStateOf<Long?>(null) }
    val exoPlayer = remember(context) { ExoPlayer.Builder(context).build().apply {
        repeatMode = Player.REPEAT_MODE_OFF
    } }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }
    LaunchedEffect(selectedVideoUri, exoPlayer) {
        previewIsPlaying = false
        playbackPositionMs = 0L
        videoDurationMs = 0L
        videoAspectRatio = 16f / 9f
        if (selectedVideoUri != null) {
            exoPlayer.setMediaItem(MediaItem.fromUri(selectedVideoUri))
            exoPlayer.prepare()
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }
    LaunchedEffect(exoPlayer, previewIsPlaying, selectedVideoUri) {
        while (isActive && selectedVideoUri != null) {
            playbackPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val frameSize = exoPlayer.videoSize
            if (frameSize.width > 0 && frameSize.height > 0) {
                videoAspectRatio = (frameSize.width * frameSize.pixelWidthHeightRatio / frameSize.height).coerceIn(0.35f, 3f)
            }
            val duration = exoPlayer.duration
            if (duration > 0L && duration != androidx.media3.common.C.TIME_UNSET) {
                videoDurationMs = duration
            }
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                previewIsPlaying = false
            }
            if (previewIsPlaying) delay(33L) else delay(250L)
        }
    }
    val activePreviewCue = subtitles.firstOrNull {
        playbackPositionMs >= it.startMs && playbackPositionMs < it.endMs
    }
    var cropLeft by remember { mutableStateOf(0.12f) }
    var cropTop by remember { mutableStateOf(0.25f) }
    var cropRight by remember { mutableStateOf(0.88f) }
    var cropBottom by remember { mutableStateOf(0.78f) }
    var cropSelectionEnabled by remember { mutableStateOf(true) }
    val resourceMonitor = remember { AndroidDeviceResourceMonitor() }
    val resourceSnapshot = remember(context) { resourceMonitor.snapshot(context) }
    val recommendedProfile = remember(resourceSnapshot) { resourceMonitor.recommendedProfile(resourceSnapshot) }
    var selectedProfile by remember(recommendedProfile) {
        mutableStateOf(
            when (recommendedProfile) {
                com.contentautomation.videoeditor.domain.ProcessingProfile.LOW_MEMORY -> "Tiết kiệm"
                com.contentautomation.videoeditor.domain.ProcessingProfile.BALANCED -> "Cân bằng"
                com.contentautomation.videoeditor.domain.ProcessingProfile.PERFORMANCE -> "Hiệu năng"
            }
        )
    }

        val coroutineScope = rememberCoroutineScope()
    var isOcrRunning by remember { mutableStateOf(false) }
    var recognitionProgress by remember { mutableStateOf(0f) }
    var isSpeechModelDownloading by remember { mutableStateOf(false) }
    var isSpeechRunning by remember { mutableStateOf(false) }
    var isTranslationRunning by remember { mutableStateOf(false) }
    var translationProgress by remember { mutableStateOf(0f) }
    var isDubbingRunning by remember { mutableStateOf(false) }
    var isExportRunning by remember { mutableStateOf(false) }
    var burnInSubtitles by remember { mutableStateOf(false) }
    var overlayText by remember { mutableStateOf("") }
    var overlayPosition by remember { mutableStateOf("bottom") }
    var overlayFontSize by remember { mutableStateOf(36) }
    var overlayColor by remember { mutableStateOf("white") }
    var overlayAlignment by remember { mutableStateOf("center") }
    var logoUri by remember { mutableStateOf<Uri?>(null) }
    var logoWidth by remember { mutableStateOf(180) }
    var logoPosition by remember { mutableStateOf("bottom-right") }
    var logoOpacity by remember { mutableStateOf(1f) }
    var blurStrength by remember { mutableStateOf(0f) }
    var maskEnabled by remember { mutableStateOf(false) }
    var maskX by remember { mutableStateOf("30") }
    var maskY by remember { mutableStateOf("30") }
    var maskWidth by remember { mutableStateOf("40") }
    var maskHeight by remember { mutableStateOf("25") }
    var cropRatio by remember { mutableStateOf("original") }
    var rotationDegrees by remember { mutableStateOf(0) }
    var flipHorizontal by remember { mutableStateOf(false) }
    var flipVertical by remember { mutableStateOf(false) }
    var brightness by remember { mutableStateOf(0f) }
    var contrast by remember { mutableStateOf(1f) }
    var saturation by remember { mutableStateOf(1f) }
    var originalAudioVolume by remember { mutableStateOf(100) }
    var trimStartSeconds by remember { mutableStateOf("0") }
    var trimEndSeconds by remember { mutableStateOf("0") }
    var playbackSpeed by remember { mutableStateOf(1f) }
    var videoFadeInMs by remember { mutableStateOf(0L) }
    var audioFadeInMs by remember { mutableStateOf(0L) }
    var voiceVolume by remember { mutableStateOf(100) }
    val speechModelManager = remember(context) { SherpaOnnxChineseModelManager(context) }
    var hasSpeechModel by remember(context) { mutableStateOf(speechModelManager.isInstalled()) }
    val processingProfile = when (selectedProfile) {
        "Tiết kiệm" -> ProcessingProfile.LOW_MEMORY
        "Hiệu năng" -> ProcessingProfile.PERFORMANCE
        else -> ProcessingProfile.BALANCED
    }

    val importSrtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Không đọc được tệp phụ đề.")
            }.onSuccess { raw ->
                val parsed = SrtCodec.parse(raw)
                subtitles.clear()
                subtitles.addAll(parsed)
                statusMessage = "Đã nhập ${parsed.size} đoạn phụ đề."
            }.onFailure { statusMessage = it.message ?: "Không thể nhập phụ đề." }
        }
    }
    val exportSrtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/x-subrip")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(SrtCodec.format(subtitles.toList(), useTranslation = true))
                } ?: error("Không thể tạo tệp phụ đề.")
            }.onSuccess { statusMessage = "Đã xuất tệp SRT." }
                .onFailure { statusMessage = it.message ?: "Xuất SRT thất bại." }
        }
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        logoUri = uri
        statusMessage = if (uri != null) "Đã chọn ảnh logo." else "Đã hủy chọn logo."
    }

    val exportVideoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("video/mp4")
    ) { uri ->
        if (uri != null) {
            val videoUri = selectedVideoUri
            if (videoUri == null) {
                statusMessage = "Hãy chọn video nguồn trước khi xuất."
            } else if (!isExportRunning) {
                isExportRunning = true
                val exportCues = subtitles.toList()
                val hasVoice = exportCues.any { !it.voiceAudioPath.isNullOrBlank() }
                statusMessage = when {
                    burnInSubtitles && hasVoice -> "Đang đốt phụ đề, trộn giọng đọc và xuất MP4..."
                    burnInSubtitles -> "Đang đốt phụ đề lên hình và xuất MP4..."
                    hasVoice -> "Đang ghép giọng đọc và đóng gói video MP4..."
                    else -> "Đang nhúng phụ đề vào video MP4..."
                }
                coroutineScope.launch {
                    val result = runCatching {
                        FfmpegDubbingExporter(context).export(
                            videoUri = videoUri,
                            cues = exportCues,
                            outputUri = uri,
                            burnInSubtitles = burnInSubtitles,
                            overlayText = overlayText,
                            overlayPosition = overlayPosition,
                            logoUri = logoUri,
                            blurStrength = blurStrength.toInt(),
                            maskEnabled = maskEnabled,
                            maskX = maskX.toIntOrNull() ?: 30,
                            maskY = maskY.toIntOrNull() ?: 30,
                            maskWidth = maskWidth.toIntOrNull() ?: 40,
                            maskHeight = maskHeight.toIntOrNull() ?: 25,
                            cropRatio = cropRatio,
                            rotationDegrees = rotationDegrees,
                            flipHorizontal = flipHorizontal,
                            flipVertical = flipVertical,
                            brightness = brightness,
                            contrast = contrast,
                            saturation = saturation,
                            originalAudioVolume = originalAudioVolume,
                            overlayFontSize = overlayFontSize,
                            overlayColor = overlayColor,
                            overlayAlignment = overlayAlignment,
                            logoWidth = logoWidth,
                            logoPosition = logoPosition,
                            logoOpacity = logoOpacity,
                            trimStartMs = ((trimStartSeconds.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) * 1000).toLong(),
                            trimEndMs = ((trimEndSeconds.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) * 1000).toLong(),
                            playbackSpeed = playbackSpeed,
                            videoFadeInMs = videoFadeInMs,
                            audioFadeInMs = audioFadeInMs,
                            voiceVolume = voiceVolume
                        )
                    }
                    result.onSuccess {
                        statusMessage = if (exportCues.any { !it.voiceAudioPath.isNullOrBlank() }) "Đã xuất video MP4 có giọng lồng tiếng và lớp biên tập." else if (exportCues.any { it.displayText(useTranslation = true).isNotBlank() }) "Đã xuất video MP4 kèm phụ đề." else if (overlayText.isNotBlank() || logoUri != null || blurStrength > 0f || maskEnabled) "Đã xuất video MP4 có lớp phủ và hiệu ứng." else "Đã xuất video MP4."
                    }.onFailure {
                        statusMessage = "Xuất video thất bại: ${it.message ?: "Lỗi không xác định"}"
                    }
                    isExportRunning = false
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(StudioBg).padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {

        Column(
            Modifier.fillMaxWidth().padding(top = 4.dp, start = 48.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GText("MUCHI Edit", 16.sp, weight = FontWeight.Bold, color = Color.White)
                Text("AI UHD", modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(StudioCyan.copy(alpha = 0.16f)).padding(horizontal = 6.dp, vertical = 3.dp), color = StudioCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (selectedVideoUri == null) {
                    OutlinedButton(onClick = onImportVideo, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) { Text("+ Thêm video") }
                }
            }
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GText("Video", 13.sp, weight = FontWeight.SemiBold, color = EditInk)
                Spacer(Modifier.weight(1f))
                GText(selectedVideoName ?: "Chưa chọn", 11.sp, color = EditMuted)
            }
            if (selectedVideoUri != null) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(videoAspectRatio)
                        .clip(RoundedCornerShape(12.dp)).background(Color.Black)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { viewContext ->
                            PlayerView(viewContext).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        },
                        update = { it.player = exoPlayer }
                    )
                    if (activePreviewCue != null) {
                        val subtitleText = when (subtitleDisplayMode) {
                            "Gốc" -> activePreviewCue.sourceText
                            "Song ngữ" -> listOf(activePreviewCue.sourceText, activePreviewCue.translatedText)
                                .filter { it.isNotBlank() }.joinToString("\n")
                            else -> activePreviewCue.displayText(useTranslation = true)
                        }
                        if (subtitleText.isNotBlank()) {
                            Text(
                                subtitleText,
                                modifier = Modifier.align(Alignment.BottomCenter)
                                    .padding(horizontal = 16.dp, vertical = 18.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                    if (cropSelectionEnabled) {
                        CropSelectionOverlay(cropLeft, cropTop, cropRight, cropBottom, videoAspectRatio) { l, t, r, b ->
                            cropLeft = l
                            cropTop = t
                            cropRight = r
                            cropBottom = b
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (previewIsPlaying) {
                                exoPlayer.pause()
                                previewIsPlaying = false
                            } else {
                                if (videoDurationMs > 0L && playbackPositionMs >= videoDurationMs) {
                                    exoPlayer.seekTo(0L)
                                }
                                exoPlayer.play()
                                previewIsPlaying = true
                            }
                        }
                    ) {
                        Icon(
                            if (previewIsPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (previewIsPlaying) "Tạm dừng" else "Phát",
                            tint = StudioCyan
                        )
                    }
                    Text(formatEditorTime(playbackPositionMs), color = Color.White, fontSize = 10.sp)
                    Slider(
                        value = playbackPositionMs.toFloat().coerceAtMost(videoDurationMs.coerceAtLeast(1L).toFloat()),
                        onValueChange = { exoPlayer.seekTo(it.toLong()); playbackPositionMs = it.toLong() },
                        valueRange = 0f..videoDurationMs.coerceAtLeast(1L).toFloat(),
                        modifier = Modifier.weight(1f)
                    )
                    Text(formatEditorTime(videoDurationMs), color = EditMuted, fontSize = 10.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Dịch VI", "Gốc", "Song ngữ").forEach { mode ->
                        val selected = subtitleDisplayMode == mode
                        Text(
                            mode,
                            modifier = Modifier.clip(RoundedCornerShape(7.dp))
                                .background(if (selected) StudioCyan else Color(0xFF303640))
                                .clickable { subtitleDisplayMode = mode }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            color = if (selected) StudioBg else EditInk,
                            fontSize = 10.sp
                        )
                    }
                }
                GText(selectedVideoName ?: "Video đã chọn", 11.sp, color = EditMuted)
            } else {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(videoAspectRatio)
                        .clip(RoundedCornerShape(9.dp)).background(StudioPanel),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        androidx.compose.material3.Icon(Icons.Outlined.Movie, contentDescription = null, tint = EditMuted, modifier = Modifier.size(30.dp))
                        GText("Chưa có video", 13.sp, color = EditMuted)
                    }
                }
            }
        }

        if (subtitles.isNotEmpty()) {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Phụ đề • ${subtitles.size} đoạn", Icons.Outlined.ClosedCaption)
                    Spacer(Modifier.weight(1f))
                    Text(
                        formatEditorTime(playbackPositionMs),
                        color = StudioCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                subtitles.forEachIndexed { index, cue ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .background(if (selectedSubtitleId == cue.id) EditSurface else Color.Transparent)
                            .clickable { selectedSubtitleId = cue.id }
                            .padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "${index + 1}  ${formatEditorTime(cue.startMs)} – ${formatEditorTime(cue.endMs)}",
                            color = StudioCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = cue.translatedText.ifBlank { cue.sourceText },
                            onValueChange = { edited ->
                                subtitles[index] = cue.copy(translatedText = edited)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Nội dung phụ đề", color = EditMuted) },
                            textStyle = androidx.compose.ui.text.TextStyle(color = EditInk, fontSize = 13.sp),
                            minLines = 1,
                            maxLines = 3
                        )
                    }
                }
            }
        }

        if (showToolSheet) {
            ModalBottomSheet(
                onDismissRequest = { showToolSheet = false },
                containerColor = StudioPanel,
                contentColor = EditInk,
                dragHandle = {
                    Box(
                        Modifier.padding(vertical = 8.dp).size(width = 42.dp, height = 4.dp)
                            .clip(RoundedCornerShape(4.dp)).background(EditMuted)
                    )
                }
            ) {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                if (activeTool == "AI") {
        SectionCard {
            SectionTitle("2. Nhận diện và dịch", Icons.Outlined.Language)
            LanguageDropdown(
                label = "Ngôn ngữ nguồn",
                value = sourceLanguage,
                options = listOf("Tự động nhận diện", "Tiếng Trung", "Tiếng Anh", "Tiếng Việt", "Tiếng Nhật", "Tiếng Hàn"),
                onSelect = { sourceLanguage = it }
            )
            LanguageDropdown(
                label = "Ngôn ngữ đích",
                value = targetLanguage,
                options = listOf("Tiếng Việt", "Tiếng Anh", "Tiếng Trung", "Tiếng Nhật", "Tiếng Hàn"),
                onSelect = { targetLanguage = it }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("OCR" to "Nhận diện chữ", "STT" to "Nhận diện lời nói").forEach { (mode, label) ->
                    val selected = recognitionMode == mode
                    Text(
                        label,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                            .background(if (selected) StudioCyan else EditSurface)
                            .clickable { recognitionMode = mode }
                            .padding(vertical = 11.dp, horizontal = 6.dp),
                        color = if (selected) Color(0xFF071013) else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            if (recognitionMode == "STT") {
            WorkflowRow("Nhận diện lời nói (STT)", "Tạo văn bản kèm mốc thời gian", Icons.Outlined.Mic)
            Button(
                onClick = {
                    if (isSpeechModelDownloading || hasSpeechModel) return@Button
                    isSpeechModelDownloading = true
                    statusMessage = "Đang tải mô hình STT tiếng Trung/Anh (~82 MB)..."
                    coroutineScope.launch {
                        val result = runCatching { speechModelManager.download() }
                        hasSpeechModel = speechModelManager.isInstalled()
                        statusMessage = if (result.isSuccess && hasSpeechModel) {
                            "Đã cài mô hình STT offline tiếng Trung/Anh."
                        } else {
                            "Tải mô hình STT thất bại: " + (result.exceptionOrNull()?.message ?: "Không xác minh được mô hình")
                        }
                        isSpeechModelDownloading = false
                    }
                },
                enabled = !hasSpeechModel && !isSpeechModelDownloading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    when {
                        hasSpeechModel -> "Đã cài mô hình STT tiếng Trung/Anh"
                        isSpeechModelDownloading -> "Đang tải mô hình STT..."
                        else -> "Tải mô hình STT tiếng Trung/Anh (~82 MB)"
                    }
                )
            }
            Button(
                onClick = {
                    val videoUri = selectedVideoUri ?: return@Button
                    if (isSpeechRunning) return@Button
                    isSpeechRunning = true
                    recognitionProgress = 0f
                    statusMessage = "Đang chuẩn bị nhận diện lời nói..."
                    coroutineScope.launch {
                        val result = runCatching {
                            withContext(Dispatchers.IO) {
                                SherpaOnnxVideoSpeechRecognizer(speechModelManager).recognizeWithProgress(
                                    context = context,
                                    videoUri = videoUri,
                                    profile = processingProfile,
                                    sourceLanguage = sourceLanguage,
                                    onProgress = { progress, message ->
                                        withContext(Dispatchers.Main) {
                                            recognitionProgress = progress
                                            statusMessage = message
                                        }
                                    }
                                )
                            }
                        }
                        result.onSuccess { found ->
                            subtitles.clear()
                            val nextId = 1L
                            subtitles.addAll(found.mapIndexed { index, item ->
                                SubtitleCue(
                                    id = nextId + index,
                                    startMs = item.startMs,
                                    endMs = item.endMs.coerceAtLeast(item.startMs + 500L),
                                    sourceText = item.text
                                )
                            })
                            statusMessage = if (found.isEmpty()) {
                                "STT hoàn tất: không nhận diện được lời nói."
                            } else {
                                "STT hoàn tất: " + found.size + " đoạn. Mốc thời gian hiện chia theo cửa sổ 10 giây."
                            }
                        }.onFailure {
                            statusMessage = "STT thất bại: " + (it.message ?: "Lỗi không xác định")
                        }
                        isSpeechRunning = false
                        if (result.isSuccess) recognitionProgress = 1f
                    }
                },
                enabled = selectedVideoUri != null && hasSpeechModel && !isSpeechRunning,
                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF071013), disabledContainerColor = StudioPanel, disabledContentColor = EditMuted),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isSpeechRunning) "Đang nhận diện lời nói..." else "Nhận diện lời nói trong video")
            }
            }
            if (recognitionMode == "OCR") {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                WorkflowRow("Nhận diện chữ trong hình (OCR)", "Chỉ đọc nội dung bên trong khung chọn", Icons.Outlined.TextFields)
                if (isOcrRunning) {
                    LinearProgressIndicator(
                        progress = recognitionProgress,
                        modifier = Modifier.fillMaxWidth(),
                        color = StudioCyan,
                        trackColor = EditBorder
                    )
                    Text("Đang quét khung hình: ${(recognitionProgress * 100).toInt()}%", color = EditMuted, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (cropSelectionEnabled) "Vùng chọn OCR: bật" else "Vùng chọn OCR: tắt",
                        color = StudioCyan,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = { cropSelectionEnabled = !cropSelectionEnabled }) {
                        Text(if (cropSelectionEnabled) "Toàn khung" else "Chọn vùng")
                    }
                    OutlinedButton(onClick = {
                        cropLeft = 0.12f; cropTop = 0.25f; cropRight = 0.88f; cropBottom = 0.78f
                        cropSelectionEnabled = true
                    }) { Text("Đặt lại") }
                }
                Button(
                    onClick = {
                        val videoUri = selectedVideoUri
                        if (videoUri == null || isOcrRunning) return@Button
                        isOcrRunning = true
                        recognitionProgress = 0f
                        statusMessage = "Đang chuẩn bị mô hình và quét vùng chữ đã chọn..."
                        coroutineScope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) {
                                    val normalizedSource = sourceLanguage.trim().lowercase()
                                    val chineseSource = normalizedSource.contains("中文") ||
                                        normalizedSource.contains("chinese") ||
                                        normalizedSource.contains("trung") ||
                                        normalizedSource == "zh" || normalizedSource.startsWith("zh-")
                                    val automaticSource = normalizedSource.contains("tự động") ||
                                        normalizedSource.contains("auto") ||
                                        normalizedSource.isBlank()
                                    val cropL = if (cropSelectionEnabled) cropLeft else 0f
                                    val cropT = if (cropSelectionEnabled) cropTop else 0f
                                    val cropR = if (cropSelectionEnabled) cropRight else 1f
                                    val cropB = if (cropSelectionEnabled) cropBottom else 1f
                                    val mlKitRecognizer = MlKitVideoTextRecognizer()
                                    if (chineseSource || automaticSource) {
                                        try {
                                            val paddleResults = PaddleVideoTextRecognizer(
                                                PaddleOcrModelManager(context)
                                            ).recognize(
                                                context = context,
                                                videoUri = videoUri,
                                                sampleIntervalMs = 1500L,
                                                profile = processingProfile,
                                                sourceLanguage = sourceLanguage,
                                                cropLeft = cropL,
                                                cropTop = cropT,
                                                cropRight = cropR,
                                                cropBottom = cropB,
                                                onProgress = { progress ->
                                                    withContext(Dispatchers.Main) {
                                                        recognitionProgress = progress
                                                        statusMessage = "Đang nhận diện chữ: ${(progress * 100).toInt()}%"
                                                    }
                                                }
                                            )
                                            if (automaticSource && paddleResults.isEmpty()) {
                                                mlKitRecognizer.recognize(
                                                    context = context,
                                                    videoUri = videoUri,
                                                    sampleIntervalMs = 1500L,
                                                    profile = processingProfile,
                                                    sourceLanguage = sourceLanguage,
                                                    cropLeft = cropL,
                                                    cropTop = cropT,
                                                    cropRight = cropR,
                                                    cropBottom = cropB
                                                )
                                            } else paddleResults
                                        } catch (error: Exception) {
                                            if (!automaticSource) throw error
                                            mlKitRecognizer.recognize(
                                                context = context,
                                                videoUri = videoUri,
                                                sampleIntervalMs = 1500L,
                                                profile = processingProfile,
                                                sourceLanguage = sourceLanguage,
                                                cropLeft = cropL,
                                                cropTop = cropT,
                                                cropRight = cropR,
                                                cropBottom = cropB
                                            )
                                        }
                                    } else {
                                        mlKitRecognizer.recognize(
                                            context = context,
                                            videoUri = videoUri,
                                            sampleIntervalMs = 1500L,
                                            profile = processingProfile,
                                            sourceLanguage = sourceLanguage,
                                            cropLeft = cropL,
                                            cropTop = cropT,
                                            cropRight = cropR,
                                            cropBottom = cropB
                                        )
                                    }
                                }
                            }
                            result.onSuccess { found ->
                                subtitles.clear()
                                val nextId = 1L
                                val converted = found.mapIndexed { index, item ->
                                    SubtitleCue(
                                        id = nextId + index,
                                        startMs = item.startMs,
                                        endMs = item.endMs.coerceAtLeast(item.startMs + 500L),
                                        sourceText = item.text
                                    )
                                }
                                subtitles.addAll(converted)
                                statusMessage = if (converted.isEmpty()) {
                                    "OCR hoàn tất: không tìm thấy chữ trong video."
                                } else {
                                    "OCR hoàn tất: đã nhận diện ${converted.size} đoạn chữ."
                                }
                            }.onFailure {
                                statusMessage = "OCR thất bại: ${it.message ?: "Lỗi không xác định"}"
                            }
                            isOcrRunning = false
                            if (result.isSuccess) recognitionProgress = 1f
                        }
                    },
                    enabled = selectedVideoUri != null && !isOcrRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = EditInk),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isOcrRunning) "Đang nhận diện..." else "Quét chữ trong video")
                }
            }
            }
            WorkflowRow("Dịch theo ngữ cảnh", "Hai mô hình Gemini dự phòng • API trong Cài đặt", Icons.Outlined.Language, status = "2 AI")
            if (isTranslationRunning) {
                LinearProgressIndicator(progress = translationProgress, modifier = Modifier.fillMaxWidth(), color = StudioCyan, trackColor = EditBorder)
                Text(statusMessage, color = EditMuted, fontSize = 11.sp)
            }
            Button(
                onClick = {
                    if (isTranslationRunning || subtitles.isEmpty()) return@Button
                    isTranslationRunning = true
                    translationProgress = 0f
                    statusMessage = "Đang khởi động hai mô hình dịch dự phòng..."
                    val sourceCues = subtitles.toList()
                    coroutineScope.launch {
                        val result = runCatching {
                            withContext(Dispatchers.IO) {
                                AiSubtitleTranslator().translate(
                                    cues = sourceCues,
                                    sourceLanguage = sourceLanguage,
                                    targetLanguage = targetLanguage,
                                    geminiApiKey = vm.getSavedApiKeys()["gemini"].orEmpty(),
                                    onProgress = { message ->
                                        withContext(Dispatchers.Main) {
                                            statusMessage = message
                                            Regex("(\\\\d+)/(\\\\d+) đoạn").find(message)?.let { match ->
                                                val done = match.groupValues[1].toFloatOrNull() ?: 0f
                                                val total = match.groupValues[2].toFloatOrNull() ?: 1f
                                                translationProgress = (done / total).coerceIn(0f, 1f)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                        result.onSuccess { translated ->
                            subtitles.clear()
                            subtitles.addAll(translated)
                            translationProgress = 1f
                            statusMessage = "Đã dịch ${translated.size} đoạn phụ đề sang ${targetLanguage}."
                        }.onFailure {
                            statusMessage = "Dịch phụ đề thất bại: ${it.message ?: "Lỗi không xác định"}"
                        }
                        isTranslationRunning = false
                    }
                },
                enabled = subtitles.isNotEmpty() && !isTranslationRunning,
                colors = ButtonDefaults.buttonColors(containerColor = EditInk),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isTranslationRunning) "Đang dịch phụ đề..." else "Dịch toàn bộ ${subtitles.size} đoạn")
            }
            GText("OCR offline hỗ trợ Latin/Việt và Trung. STT hiện dùng mô hình offline tiếng Trung/Anh; mốc thời gian chia theo cửa sổ 10 giây. Dịch dùng trực tiếp API Gemini đã lưu trong Cài đặt > API.", 11.sp, color = EditMuted)
        }

        }

        if (activeTool == "Phụ đề") {
        SectionCard {
            SectionTitle("3. Phụ đề", Icons.Outlined.ClosedCaption)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { importSrtLauncher.launch(arrayOf("application/x-subrip", "text/plain", "*/*")) }) {
                    Text("Nhập SRT")
                }
                OutlinedButton(onClick = { exportSrtLauncher.launch("muchi-subtitles.srt") }, enabled = subtitles.isNotEmpty()) {
                    Text("Xuất SRT")
                }
            }
            OutlinedTextField(
                value = subtitleDraft,
                onValueChange = { subtitleDraft = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Thêm nội dung phụ đề thủ công") },
                minLines = 2
            )
            Button(
                onClick = {
                    val nextId = (subtitles.maxOfOrNull { it.id } ?: 0L) + 1L
                    subtitles.add(SubtitleCue(nextId, (nextId - 1L) * 3000L, nextId * 3000L, subtitleDraft.trim()))
                    subtitleDraft = ""
                    statusMessage = "Đã thêm đoạn phụ đề thủ công."
                },
                enabled = subtitleDraft.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EditInk)
            ) { Text("Thêm đoạn phụ đề") }
            val activeCueIndex = subtitles.indexOfFirst { it.id == selectedSubtitleId }
            if (activeCueIndex >= 0) {
                val activeCue = subtitles[activeCueIndex]
                Divider(color = EditBorder)
                GText("Đang chỉnh sửa • ${formatEditorTime(activeCue.startMs)}", 11.sp, color = StudioCyan, weight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = activeCue.translatedText,
                    onValueChange = { subtitles[activeCueIndex] = activeCue.copy(translatedText = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Bản dịch đang chọn") },
                    minLines = 2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        playbackPositionMs = activeCue.startMs
                        exoPlayer.seekTo(activeCue.startMs)
                    }) { Text("Tới đoạn") }
                    OutlinedButton(onClick = { selectedSubtitleId = null }) { Text("Bỏ chọn") }
                }
            }
            if (subtitles.isEmpty()) {
                GText("Chưa có đoạn phụ đề. Bạn có thể nhập tệp SRT hoặc thêm nội dung thủ công.", 12.sp, color = EditMuted)
            } else {
                subtitles.forEachIndexed { index, cue ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GText("Đoạn #${index + 1}", 10.sp, weight = FontWeight.SemiBold, color = EditMuted)
                            Spacer(Modifier.weight(1f))
                            Text(
                                "Xóa",
                                modifier = Modifier.clickable { subtitles.remove(cue) }.padding(5.dp),
                                color = EditMuted,
                                fontSize = 11.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = SrtCodec.formatTimestamp(cue.startMs),
                                onValueChange = { value ->
                                    parseEditorTimecode(value)?.let { time ->
                                        if (time < cue.endMs) subtitles[index] = cue.copy(startMs = time)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                label = { Text("Bắt đầu") },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = SrtCodec.formatTimestamp(cue.endMs),
                                onValueChange = { value ->
                                    parseEditorTimecode(value)?.let { time ->
                                        if (time > cue.startMs) subtitles[index] = cue.copy(endMs = time)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                label = { Text("Kết thúc") },
                                singleLine = true
                            )
                        }
                        OutlinedTextField(
                            value = cue.sourceText,
                            onValueChange = { value -> subtitles[index] = cue.copy(sourceText = value) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Văn bản gốc") },
                            minLines = 1
                        )
                        OutlinedTextField(
                            value = cue.translatedText,
                            onValueChange = { value -> subtitles[index] = cue.copy(translatedText = value) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Bản dịch") },
                            minLines = 1
                        )
                    }
                    if (index != subtitles.lastIndex) Divider(color = EditBorder)
                }
            }
        }

        }

        if (activeTool == "Lồng tiếng") {
        SectionCard {
            SectionTitle("4. Lồng tiếng và âm thanh", Icons.Outlined.AudioFile)
            WorkflowRow(
                "Tạo giọng đọc từ bản dịch",
                "Dùng giọng TTS đã cài trên Android, không cần tải mô hình",
                Icons.Outlined.Mic,
                status = if (subtitles.any { !it.voiceAudioPath.isNullOrBlank() }) "Đã tạo" else "Android TTS"
            )
            Button(
                onClick = {
                    if (isDubbingRunning || subtitles.none { it.translatedText.isNotBlank() }) return@Button
                    isDubbingRunning = true
                    statusMessage = "Đang tạo từng đoạn giọng đọc bằng Android TTS..."
                    val sourceCues = subtitles.toList()
                    coroutineScope.launch {
                        val result = runCatching {
                            AndroidTextToSpeechDubbingEngine(context).generateAll(
                                cues = sourceCues,
                                language = targetLanguage,
                                speed = 1f
                            )
                        }
                        result.onSuccess { dubbed ->
                            subtitles.clear()
                            subtitles.addAll(dubbed)
                            val count = dubbed.count { !it.voiceAudioPath.isNullOrBlank() }
                            statusMessage = "Đã tạo $count tệp giọng đọc. Âm thanh đang lưu trong bộ nhớ ứng dụng."
                        }.onFailure {
                            statusMessage = "Lồng tiếng thất bại: ${it.message ?: "Lỗi không xác định"}"
                        }
                        isDubbingRunning = false
                    }
                },
                enabled = subtitles.any { it.translatedText.isNotBlank() } && !isDubbingRunning,
                colors = ButtonDefaults.buttonColors(containerColor = EditInk),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isDubbingRunning) "Đang tạo giọng đọc..." else "Tạo giọng đọc cho phụ đề đã dịch")
            }
            WorkflowRow("Phối âm thanh", "Ghép giọng đọc với video và nhạc nền", Icons.Outlined.AudioFile)
            GText(
                "Mỗi câu được tạo thành một tệp WAV riêng. Có thể chỉnh mốc thời gian và nội dung từng câu trước khi xuất MP4.",
                11.sp,
                color = EditMuted
            )
        }

        }

        if (activeTool == "Hình ảnh") {
        SectionCard {
            SectionTitle("5. Lớp văn bản", Icons.Outlined.TextFields)
            OutlinedTextField(
                value = overlayText,
                onValueChange = { overlayText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Chữ phủ lên video") },
                placeholder = { Text("Nhập tiêu đề, watermark hoặc ghi chú...") },
                minLines = 2,
                maxLines = 4
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("top" to "Trên", "middle" to "Giữa", "bottom" to "Dưới").forEach { (position, label) ->
                    val selected = overlayPosition == position
                    Text(
                        label,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .background(if (selected) StudioCyan else Color(0xFF303640))
                            .clickable { overlayPosition = position }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        color = if (selected) StudioBg else EditInk,
                        fontSize = 11.sp
                    )
                }
            }
            GText("Cỡ chữ", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(20 to "Nhỏ", 36 to "Vừa", 56 to "Lớn", 76 to "Rất lớn").forEach { (value, label) ->
                    val selected = overlayFontSize == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { overlayFontSize = value }.padding(horizontal = 9.dp, vertical = 7.dp), color = if (selected) StudioBg else EditInk, fontSize = 10.sp)
                }
            }
            GText("Màu chữ", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("white" to "Trắng", "yellow" to "Vàng", "red" to "Đỏ", "cyan" to "Xanh", "black" to "Đen").forEach { (value, label) ->
                    val selected = overlayColor == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { overlayColor = value }.padding(horizontal = 9.dp, vertical = 7.dp), color = if (selected) StudioBg else EditInk, fontSize = 10.sp)
                }
            }
            GText("Căn chữ", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("left" to "Trái", "center" to "Giữa", "right" to "Phải").forEach { (value, label) ->
                    val selected = overlayAlignment == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { overlayAlignment = value }.padding(horizontal = 10.dp, vertical = 7.dp), color = if (selected) StudioBg else EditInk, fontSize = 10.sp)
                }
            }
            GText("Chữ được render trực tiếp vào hình khi xuất MP4, có thể tùy chỉnh cỡ, màu, vị trí và căn lề.", 11.sp, color = EditMuted)
        }

        SectionCard {
            SectionTitle("6. Logo hình ảnh", Icons.Outlined.Movie)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { logoPickerLauncher.launch(arrayOf("image/png", "image/jpeg", "image/webp", "image/*")) }) {
                    Text(if (logoUri == null) "Chọn ảnh logo" else "Đổi ảnh logo")
                }
                if (logoUri != null) {
                    Text("Đã chọn", color = EditMuted, fontSize = 11.sp)
                    Text("Xóa", modifier = Modifier.clickable { logoUri = null }.padding(6.dp), color = EditMuted, fontSize = 11.sp)
                }
            }
            GText("Kích thước logo: " + logoWidth + " px", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(96 to "Nhỏ", 180 to "Vừa", 280 to "Lớn", 420 to "Rất lớn").forEach { (value, label) ->
                    val selected = logoWidth == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { logoWidth = value }.padding(horizontal = 9.dp, vertical = 7.dp), color = if (selected) StudioBg else EditInk, fontSize = 10.sp)
                }
            }
            GText("Vị trí logo", 12.sp, weight = FontWeight.Medium, color = EditInk)
            listOf(listOf("top-left" to "Trên trái", "top-right" to "Trên phải"), listOf("bottom-left" to "Dưới trái", "bottom-right" to "Dưới phải")).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    line.forEach { (value, label) ->
                        val selected = logoPosition == value
                        Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { logoPosition = value }.padding(horizontal = 10.dp, vertical = 7.dp), color = if (selected) StudioBg else EditInk, fontSize = 10.sp)
                    }
                }
            }
            GText("Độ mờ logo: " + (logoOpacity * 100).toInt() + "%", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Slider(value = logoOpacity, onValueChange = { logoOpacity = it }, valueRange = 0.1f..1f)
            GText("Logo giữ nguyên tỷ lệ ảnh. Khi có logo, video sẽ mã hóa lại để ghép lớp hình.", 11.sp, color = EditMuted)
        }

        SectionCard {
            SectionTitle("7. Làm mờ và che vùng", Icons.Outlined.Movie)
            GText("Làm mờ toàn khung hình", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(0f to "Tắt", 4f to "Nhẹ", 10f to "Vừa", 18f to "Mạnh").forEach { (value, label) ->
                    val selected = blurStrength == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(if (selected) StudioCyan else Color(0xFF303640))
                        .clickable { blurStrength = value }
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                        color = if (selected) StudioBg else EditInk, fontSize = 11.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = maskEnabled, onCheckedChange = { maskEnabled = it })
                Column(Modifier.weight(1f)) {
                    GText("Bật vùng che hình chữ nhật", 12.sp, weight = FontWeight.Medium, color = EditInk)
                    GText("Che thông tin nhạy cảm bằng lớp đen mờ 88%.", 10.sp, color = EditMuted)
                }
            }
            if (maskEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(value = maskX, onValueChange = { maskX = it.filter(Char::isDigit).take(2) }, modifier = Modifier.weight(1f), label = { Text("X (%)") }, singleLine = true)
                    OutlinedTextField(value = maskY, onValueChange = { maskY = it.filter(Char::isDigit).take(2) }, modifier = Modifier.weight(1f), label = { Text("Y (%)") }, singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(value = maskWidth, onValueChange = { maskWidth = it.filter(Char::isDigit).take(3) }, modifier = Modifier.weight(1f), label = { Text("Rộng (%)") }, singleLine = true)
                    OutlinedTextField(value = maskHeight, onValueChange = { maskHeight = it.filter(Char::isDigit).take(3) }, modifier = Modifier.weight(1f), label = { Text("Cao (%)") }, singleLine = true)
                }
            }
            GText("Tọa độ và kích thước tính theo phần trăm khung hình. Blur hiện áp dụng toàn khung; Mask che một vùng tùy chỉnh. Khi dùng hiệu ứng, video sẽ mã hóa lại.", 11.sp, color = EditMuted)
        }

        }

        if (activeTool == "Điều chỉnh") {
        SectionCard {
            Button(
                onClick = { activeTool = "Xuất" },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF071013))
            ) { Text("Cấu hình và xuất video") }
        }
        SectionCard {
            SectionTitle("8. Cắt, tốc độ và chuyển cảnh", Icons.Outlined.Movie)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = trimStartSeconds, onValueChange = { trimStartSeconds = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Bắt đầu (giây)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = trimEndSeconds, onValueChange = { trimEndSeconds = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Kết thúc (0 = hết)") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            GText("Tốc độ: " + String.format(java.util.Locale.US, "%.2fx", playbackSpeed), 12.sp, weight = FontWeight.Medium, color = EditInk)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.5f to "0.5×", 0.75f to "0.75×", 1f to "1×", 1.25f to "1.25×", 1.5f to "1.5×", 2f to "2×").forEach { (value, label) ->
                    val selected = playbackSpeed == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { playbackSpeed = value }.padding(horizontal = 8.dp, vertical = 7.dp), color = if (selected) StudioBg else EditInk, fontSize = 10.sp)
                }
            }
            GText("Mờ dần hình: " + (videoFadeInMs / 1000f) + " giây", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Slider(value = videoFadeInMs.toFloat(), onValueChange = { videoFadeInMs = it.toLong() }, valueRange = 0f..5000f)
            GText("Mờ dần âm thanh: " + (audioFadeInMs / 1000f) + " giây", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Slider(value = audioFadeInMs.toFloat(), onValueChange = { audioFadeInMs = it.toLong() }, valueRange = 0f..5000f)
            GText("Âm lượng giọng lồng tiếng: " + voiceVolume + "%", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Slider(value = voiceVolume.toFloat(), onValueChange = { voiceVolume = it.toInt() }, valueRange = 0f..200f)
        }

        SectionCard {
            SectionTitle("9. Khung hình, màu sắc và âm lượng", Icons.Outlined.Movie)
            GText("Tỷ lệ khung hình", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("original" to "Gốc", "16:9" to "16:9", "9:16" to "9:16", "1:1" to "1:1").forEach { (value, label) ->
                    val selected = cropRatio == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { cropRatio = value }.padding(horizontal = 10.dp, vertical = 8.dp), color = if (selected) StudioBg else EditInk, fontSize = 11.sp)
                }
            }
            GText("Xoay video", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "0°", 90 to "90°", 180 to "180°", 270 to "270°").forEach { (value, label) ->
                    val selected = rotationDegrees == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { rotationDegrees = value }.padding(horizontal = 10.dp, vertical = 8.dp), color = if (selected) StudioBg else EditInk, fontSize = 11.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = flipHorizontal, onCheckedChange = { flipHorizontal = it })
                GText("Lật ngang", 11.sp, color = EditInk)
                Checkbox(checked = flipVertical, onCheckedChange = { flipVertical = it })
                GText("Lật dọc", 11.sp, color = EditInk)
            }
            GText("Điều chỉnh màu", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(-0.2f to "Tối", 0f to "Gốc", 0.2f to "Sáng").forEach { (value, label) ->
                    val selected = brightness == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { brightness = value }.padding(horizontal = 10.dp, vertical = 8.dp), color = if (selected) StudioBg else EditInk, fontSize = 11.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.75f to "Tương phản thấp", 1f to "Gốc", 1.35f to "Cao").forEach { (value, label) ->
                    val selected = contrast == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { contrast = value }.padding(horizontal = 9.dp, vertical = 8.dp), color = if (selected) StudioBg else EditInk, fontSize = 10.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0f to "Trắng đen", 1f to "Màu gốc", 1.5f to "Rực màu").forEach { (value, label) ->
                    val selected = saturation == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { saturation = value }.padding(horizontal = 9.dp, vertical = 8.dp), color = if (selected) StudioBg else EditInk, fontSize = 10.sp)
                }
            }
            GText("Âm lượng âm thanh gốc: ${originalAudioVolume}%", 12.sp, weight = FontWeight.Medium, color = EditInk)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "Tắt", 25 to "25%", 50 to "50%", 100 to "100%", 150 to "150%").forEach { (value, label) ->
                    val selected = originalAudioVolume == value
                    Text(label, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) StudioCyan else Color(0xFF303640)).clickable { originalAudioVolume = value }.padding(horizontal = 9.dp, vertical = 8.dp), color = if (selected) StudioBg else EditInk, fontSize = 10.sp)
                }
            }
            GText("Các điều chỉnh được áp dụng khi xuất MP4; thay đổi hình ảnh sẽ mã hóa lại video. Âm lượng áp dụng cho tiếng gốc, không làm thay đổi mức giọng lồng tiếng.", 10.sp, color = EditMuted)
        }

        }

        if (activeTool == "Xuất") {
        SectionCard {
            SectionTitle("10. Cấu hình xử lý và xuất", Icons.Outlined.Download)
            GText("Mức sử dụng tài nguyên thiết bị", 12.sp, color = EditMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("Tiết kiệm", "Cân bằng", "Hiệu năng").forEach { profile ->
                    val selected = selectedProfile == profile
                    Text(
                        profile,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .background(if (selected) StudioCyan else Color(0xFF303640))
                            .clickable { selectedProfile = profile }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        color = if (selected) StudioBg else EditInk,
                        fontSize = 11.sp
                    )
                }
            }
            GText(
                "RAM còn trống: ${resourceSnapshot.availableMemoryBytes / 1_073_741_824.0} GB / ${resourceSnapshot.totalMemoryBytes / 1_073_741_824.0} GB • CPU: ${resourceSnapshot.cpuCoreCount} lõi",
                11.sp,
                color = EditMuted
            )
            GText(
                "Hồ sơ đề xuất: $selectedProfile • Nhiệt độ hệ thống mức ${resourceSnapshot.thermalStatus}. GPU/NPU chỉ được dùng khi engine xác nhận hỗ trợ.",
                11.sp,
                color = EditMuted
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = burnInSubtitles,
                    onCheckedChange = { burnInSubtitles = it }
                )
                Column(Modifier.weight(1f)) {
                    GText("Đốt phụ đề trực tiếp lên hình", 12.sp, weight = FontWeight.Medium, color = EditInk)
                    GText(
                        "Bật: phụ đề luôn hiển thị và video phải mã hóa lại. Tắt: giữ track phụ đề có thể bật/tắt.",
                        10.sp,
                        color = EditMuted
                    )
                }
            }
            Button(
                onClick = { exportVideoLauncher.launch("muchi-export.mp4") },
                enabled = selectedVideoUri != null &&
                    (subtitles.any { it.displayText(useTranslation = true).isNotBlank() } ||
                        subtitles.any { !it.voiceAudioPath.isNullOrBlank() } || overlayText.isNotBlank() || logoUri != null || blurStrength > 0f || maskEnabled || cropRatio != "original" || rotationDegrees != 0 || flipHorizontal || flipVertical || brightness != 0f || contrast != 1f || saturation != 1f || originalAudioVolume != 100 || trimStartSeconds.toDoubleOrNull()?.let { it > 0.0 } == true || trimEndSeconds.toDoubleOrNull()?.let { it > 0.0 } == true || playbackSpeed != 1f || videoFadeInMs > 0L || audioFadeInMs > 0L || voiceVolume != 100) &&
                    !isExportRunning,
                colors = ButtonDefaults.buttonColors(containerColor = EditInk),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isExportRunning) "Đang xuất video..." else "Xuất video MP4")
            }
            GText(
                if (subtitles.any { !it.voiceAudioPath.isNullOrBlank() }) {
                    if (burnInSubtitles) {
                        "Có lồng tiếng: mã hóa lại hình ảnh để đốt phụ đề; tiếng gốc giữ ở mức 22% và trộn với giọng đọc."
                    } else {
                        "Có lồng tiếng: giữ nguyên hình ảnh, trộn tiếng gốc ở mức 22% và nhúng phụ đề bật/tắt được."
                    }
                } else if (burnInSubtitles) {
                    "Chỉ xuất phụ đề: đốt chữ trực tiếp lên hình và giữ âm thanh gốc."
                } else {
                    "Chỉ xuất phụ đề: giữ nguyên hình ảnh, âm thanh gốc và nhúng track phụ đề bật/tắt được."
                },
                11.sp,
                color = EditMuted
            )
        }
        }

        GText(statusMessage, 11.sp, color = EditMuted)
                }
            }
        }

        }

        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "AI" to "Dịch & AI",
                "Lồng tiếng" to "Lồng tiếng",
                "Điều chỉnh" to "Điều chỉnh",
                "Hình ảnh" to "Logo & hình mờ"
            ).forEach { (tool, label) ->
                val selected = activeTool == tool
                Text(
                    label,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                        .background(if (selected) StudioCyan else StudioPanel)
                        .clickable { activeTool = tool; showToolSheet = true }
                        .padding(horizontal = 3.dp, vertical = 12.dp),
                    color = if (selected) Color(0xFF071013) else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

private fun formatEditorTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L).toInt()
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun parseEditorTimecode(value: String): Long? {
    val match = Regex("""^(\\d{2,}):(\\d{2}):(\\d{2})[,.](\\d{3})$""")
        .matchEntire(value.trim()) ?: return null
    val hours = match.groupValues[1].toLongOrNull() ?: return null
    val minutes = match.groupValues[2].toLongOrNull() ?: return null
    val seconds = match.groupValues[3].toLongOrNull() ?: return null
    val millis = match.groupValues[4].toLongOrNull() ?: return null
    if (minutes > 59L || seconds > 59L) return null
    return hours * 3_600_000L + minutes * 60_000L + seconds * 1_000L + millis
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(StudioPanel).border(1.dp, EditBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun CropSelectionOverlay(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    aspectRatio: Float,
    onChange: (Float, Float, Float, Float) -> Unit
) {
    var resizing by remember { mutableStateOf(false) }
    val currentLeft by rememberUpdatedState(left)
    val currentTop by rememberUpdatedState(top)
    val currentRight by rememberUpdatedState(right)
    val currentBottom by rememberUpdatedState(bottom)
    val currentOnChange by rememberUpdatedState(onChange)
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(aspectRatio)
            .pointerInput(aspectRatio) {
                detectDragGestures(
                    onDragStart = { point ->
                        resizing = point.x >= size.width * currentRight - 34.dp.toPx() &&
                            point.y >= size.height * currentBottom - 34.dp.toPx()
                    },
                    onDrag = { change, drag ->
                        val dx = drag.x / size.width
                        val dy = drag.y / size.height
                        if (resizing) {
                            currentOnChange(currentLeft, currentTop,
                                (currentRight + dx).coerceIn(currentLeft + 0.12f, 1f),
                                (currentBottom + dy).coerceIn(currentTop + 0.12f, 1f))
                        } else {
                            val width = currentRight - currentLeft
                            val height = currentBottom - currentTop
                            val nextLeft = (currentLeft + dx).coerceIn(0f, 1f - width)
                            val nextTop = (currentTop + dy).coerceIn(0f, 1f - height)
                            currentOnChange(nextLeft, nextTop, nextLeft + width, nextTop + height)
                        }
                    }
                )
            }
    ) {
        val l = size.width * left
        val t = size.height * top
        val r = size.width * right
        val b = size.height * bottom
        val shade = Color.Black.copy(alpha = 0.48f)
        drawRect(shade, size = Size(size.width, t))
        drawRect(shade, topLeft = Offset(0f, t), size = Size(l, b - t))
        drawRect(shade, topLeft = Offset(r, t), size = Size(size.width - r, b - t))
        drawRect(shade, topLeft = Offset(0f, b), size = Size(size.width, size.height - b))
        drawRect(StudioCyan, topLeft = Offset(l, t), size = Size(r - l, b - t), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
        drawCircle(StudioCyan, radius = 7.dp.toPx(), center = Offset(r, b))
        drawCircle(Color.White, radius = 2.5.dp.toPx(), center = Offset(r, b))
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDropdown(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, color = EditMuted) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = EditInk, fontSize = 14.sp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
        GText(title, 13.sp, weight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(start = 7.dp))
    }
}

@Composable
private fun WorkflowRow(title: String, detail: String, icon: androidx.compose.ui.graphics.vector.ImageVector, status: String = "Chưa nối") {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = EditMuted, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f).padding(start = 9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            GText(title, 12.sp, weight = FontWeight.Medium, color = EditInk)
            GText(detail, 10.sp, color = EditMuted)
        }
        GText(status, 10.sp, color = EditMuted)
    }
}

