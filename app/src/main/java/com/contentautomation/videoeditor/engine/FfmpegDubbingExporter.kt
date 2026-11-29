package com.contentautomation.videoeditor.engine

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.contentautomation.videoeditor.domain.SubtitleCue
import com.contentautomation.videoeditor.domain.SrtCodec
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Keeps the source video, mixes its original audio quietly with generated
 * voice clips, and places each voice clip at its subtitle cue start time.
 * Videos without an audio stream are exported with the generated voice only.
 */
class FfmpegDubbingExporter(private val context: Context) {

    suspend fun export(
        videoUri: Uri,
        cues: List<SubtitleCue>,
        outputUri: Uri,
        burnInSubtitles: Boolean = false,
        overlayText: String = "",
        overlayPosition: String = "bottom",
        logoUri: Uri? = null,
        blurStrength: Int = 0,
        maskEnabled: Boolean = false,
        maskX: Int = 30,
        maskY: Int = 30,
        maskWidth: Int = 40,
        maskHeight: Int = 25,
        cropRatio: String = "original",
        rotationDegrees: Int = 0,
        flipHorizontal: Boolean = false,
        flipVertical: Boolean = false,
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f,
        originalAudioVolume: Int = 100,
        overlayFontSize: Int = 36,
        overlayColor: String = "white",
        overlayAlignment: String = "center",
        logoWidth: Int = 180,
        logoPosition: String = "bottom-right",
        logoOpacity: Float = 1f,
        trimStartMs: Long = 0L,
        trimEndMs: Long = 0L,
        playbackSpeed: Float = 1f,
        videoFadeInMs: Long = 0L,
        audioFadeInMs: Long = 0L,
        voiceVolume: Int = 100
    ): Unit = withContext(Dispatchers.IO) {
        val safeTrimStart = trimStartMs.coerceAtLeast(0L)
        val safeTrimEnd = trimEndMs.coerceAtLeast(0L)
        require(safeTrimEnd == 0L || safeTrimEnd > safeTrimStart) { "Thời điểm kết thúc phải sau thời điểm bắt đầu." }
        val safeSpeed = playbackSpeed.coerceIn(0.5f, 2f)
        val safeVideoFade = videoFadeInMs.coerceIn(0L, 10_000L)
        val safeAudioFade = audioFadeInMs.coerceIn(0L, 10_000L)
        val safeVoiceVolume = voiceVolume.coerceIn(0, 200)
        val clipDurationMs = if (safeTrimEnd > 0L) safeTrimEnd - safeTrimStart else 0L
        val voiceCues = cues.filter { !it.voiceAudioPath.isNullOrBlank() && it.endMs > safeTrimStart && (safeTrimEnd == 0L || it.startMs < safeTrimEnd) }.sortedBy { it.startMs }
        val exportCues = cues.filter { it.displayText(useTranslation = true).isNotBlank() && it.endMs > safeTrimStart && (safeTrimEnd == 0L || it.startMs < safeTrimEnd) }.mapNotNull { cue ->
            val start = ((cue.startMs.coerceAtLeast(safeTrimStart) - safeTrimStart) / safeSpeed).toLong()
            val end = ((cue.endMs.coerceAtMost(if (safeTrimEnd > 0L) safeTrimEnd else cue.endMs) - safeTrimStart) / safeSpeed).toLong()
            if (end <= start) null else cue.copy(startMs = start, endMs = end)
        }
        val hasSubtitles = exportCues.isNotEmpty()
        require(voiceCues.isNotEmpty() || hasSubtitles || overlayText.isNotBlank() || logoUri != null || blurStrength > 0 || maskEnabled || cropRatio != "original" || rotationDegrees % 360 != 0 || flipHorizontal || flipVertical || brightness != 0f || contrast != 1f || saturation != 1f || originalAudioVolume != 100 || safeTrimStart > 0L || safeTrimEnd > 0L || safeSpeed != 1f || safeVideoFade > 0L || safeAudioFade > 0L || safeVoiceVolume != 100) {
            "Hãy tạo phụ đề hoặc giọng lồng tiếng trước khi xuất video."
        }

        val workDir = File(context.cacheDir, "muchi-export").apply { mkdirs() }
        check(workDir.isDirectory) { "Không tạo được thư mục xuất video." }
        val stamp = System.currentTimeMillis()
        val inputVideo = File(workDir, "source-$stamp.mp4")
        val outputVideo = File(workDir, "dubbed-$stamp.mp4")
        val subtitleFile = File(workDir, "subtitles-$stamp.srt")
        val overlayTextFile = File(workDir, "overlay-$stamp.txt")
        val logoFile = File(workDir, "logo-$stamp")
        val hasLogo = logoUri != null
        val hasOverlayText = overlayText.isNotBlank()
        val safeBlur = blurStrength.coerceIn(0, 20)
        val safeMaskX = maskX.coerceIn(0, 95)
        val safeMaskY = maskY.coerceIn(0, 95)
        val safeMaskWidth = maskWidth.coerceIn(5, 100 - safeMaskX)
        val safeMaskHeight = maskHeight.coerceIn(5, 100 - safeMaskY)
        val safeRotation = ((rotationDegrees % 360) + 360) % 360
        val safeBrightness = brightness.coerceIn(-1f, 1f)
        val safeContrast = contrast.coerceIn(0.5f, 2f)
        val safeSaturation = saturation.coerceIn(0f, 3f)
        val safeVolume = originalAudioVolume.coerceIn(0, 200)
        val safeTextSize = overlayFontSize.coerceIn(12, 96)
        val safeTextColor = overlayColor.takeIf { it in setOf("white", "yellow", "red", "cyan", "black") } ?: "white"
        val safeTextAlignment = overlayAlignment.takeIf { it in setOf("left", "center", "right") } ?: "center"
        val safeLogoWidth = logoWidth.coerceIn(48, 640)
        val safeLogoPosition = logoPosition.takeIf { it in setOf("top-left", "top-right", "bottom-left", "bottom-right") } ?: "bottom-right"
        val safeLogoOpacity = logoOpacity.coerceIn(0f, 1f)
        val logoX = if (safeLogoPosition.endsWith("left")) "24" else "W-w-24"
        val logoY = if (safeLogoPosition.startsWith("top")) "24" else "H-h-24"
        val hasTransformEffects = cropRatio != "original" || safeRotation != 0 || flipHorizontal || flipVertical || safeBrightness != 0f || safeContrast != 1f || safeSaturation != 1f || safeSpeed != 1f || safeVideoFade > 0L
        val hasVideoEffects = safeBlur > 0 || maskEnabled || hasTransformEffects || safeSpeed != 1f || safeVideoFade > 0L

        try {
            context.contentResolver.openInputStream(videoUri)?.use { input ->
                inputVideo.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Không đọc được video nguồn.")

            if (hasLogo) {
                context.contentResolver.openInputStream(requireNotNull(logoUri))?.use { input -> logoFile.outputStream().use { output -> input.copyTo(output) } } ?: error("Không đọc được ảnh logo.")
                check(logoFile.length() > 0L) { "Ảnh logo không hợp lệ." }
            }

            if (voiceCues.isEmpty()) {
                if (hasSubtitles) subtitleFile.writeText(SrtCodec.format(exportCues, useTranslation = true), Charsets.UTF_8)
                if (hasOverlayText) overlayTextFile.writeText(overlayText.trim(), Charsets.UTF_8)
                val args = mutableListOf("-y")
                if (safeTrimStart > 0L) args += listOf("-ss", "%.3f".format(java.util.Locale.US, safeTrimStart / 1000.0))
                args += listOf("-i", inputVideo.absolutePath)

                if (hasSubtitles && !burnInSubtitles) args += listOf("-i", subtitleFile.absolutePath)
                val logoInputIndex = if (hasSubtitles && !burnInSubtitles) 2 else 1
                if (hasLogo) args += listOf("-i", logoFile.absolutePath)
                val videoFilters = mutableListOf<String>()
                if (hasSubtitles && burnInSubtitles) {
                    val escapedPath = subtitleFile.absolutePath
                        .replace("\\\\", "\\\\\\\\")
                        .replace(":", "\\\\:")
                        .replace("'", "\\\\'")
                    videoFilters += "subtitles=filename='$escapedPath':force_style='FontName=Arial,FontSize=22," +
                        "PrimaryColour=&H00FFFFFF,OutlineColour=&H00000000,BorderStyle=1," +
                        "Outline=2,Shadow=1,Alignment=2,MarginV=32'"
                }
                if (safeBlur > 0) videoFilters += "boxblur=$safeBlur:2"
                if (safeSpeed != 1f) videoFilters += "setpts=PTS/${safeSpeed}"
                if (safeVideoFade > 0L) videoFilters += "fade=t=in:st=0:d=${safeVideoFade / 1000.0}"
                when (safeRotation) {
                    90 -> videoFilters += "transpose=1"
                    180 -> videoFilters += "hflip,vflip"
                    270 -> videoFilters += "transpose=2"
                }
                when (cropRatio) {
                    "16:9" -> videoFilters += "crop='min(iw,ih*16/9)':'min(ih,iw*9/16)'"
                    "9:16" -> videoFilters += "crop='min(iw,ih*9/16)':'min(ih,iw*16/9)'"
                    "1:1" -> videoFilters += "crop='min(iw,ih)':'min(iw,ih)'"
                }
                if (flipHorizontal) videoFilters += "hflip"
                if (flipVertical) videoFilters += "vflip"
                if (safeBrightness != 0f || safeContrast != 1f || safeSaturation != 1f) videoFilters += "eq=brightness=$safeBrightness:contrast=$safeContrast:saturation=$safeSaturation"
                if (maskEnabled) videoFilters += "drawbox=x=iw*$safeMaskX/100:y=ih*$safeMaskY/100:w=iw*$safeMaskWidth/100:h=ih*$safeMaskHeight/100:color=black@0.88:t=fill"
                if (hasOverlayText) {
                    val textPath = overlayTextFile.absolutePath.replace("\\\\", "\\\\\\\\").replace(":", "\\\\:").replace("'", "\\\\'")
                    val y = when (overlayPosition) { "top" -> "40"; "middle" -> "(h-th)/2"; else -> "h-th-50" }
                    val x = when (safeTextAlignment) { "left" -> "40"; "right" -> "w-text_w-40"; else -> "(w-text_w)/2" }
                    videoFilters += "drawtext=fontfile=/system/fonts/Roboto-Regular.ttf:textfile='$textPath':" +
                        "fontcolor=$safeTextColor:fontsize=$safeTextSize:borderw=3:bordercolor=black:x=$x:y=$y"
                }
                if (hasLogo) {
                    val logoGraph = mutableListOf<String>()
                    var currentVideo = "[0:v]"
                    videoFilters.forEachIndexed { index, filter ->
                        val nextVideo = "[vf$index]"
                        logoGraph += "$currentVideo$filter$nextVideo"
                        currentVideo = nextVideo
                    }
                    logoGraph += "[$logoInputIndex:v]scale=$safeLogoWidth:-1,colorchannelmixer=aa=$safeLogoOpacity[logo]"
                    logoGraph += "$currentVideo[logo]overlay=$logoX:$logoY[vout]"
                    args += listOf("-filter_complex", logoGraph.joinToString(";"), "-map", "[vout]")
                } else {
                    if (videoFilters.isNotEmpty()) args += listOf("-vf", videoFilters.joinToString(","))
                    args += listOf("-map", "0:v:0")
                }
                args += listOf("-map", "0:a?")
                if (videoFilters.isNotEmpty() || hasLogo || hasVideoEffects) {
                    args += listOf("-c:v", "libx264", "-preset", "ultrafast", "-crf", "23", "-pix_fmt", "yuv420p")
                } else {
                    args += listOf("-c:v", "copy")
                }
                if (hasSubtitles && !burnInSubtitles) args += listOf("-map", "1:s:0", "-c:s", "mov_text")
                val audioFilters = mutableListOf<String>()
                if (safeVolume != 100) audioFilters += "volume=${safeVolume / 100f}"
                if (safeSpeed != 1f) audioFilters += "atempo=$safeSpeed"
                if (safeAudioFade > 0L) audioFilters += "afade=t=in:st=0:d=${safeAudioFade / 1000.0}"
                if (audioFilters.isEmpty()) args += listOf("-c:a", "copy") else args += listOf("-af", audioFilters.joinToString(","), "-c:a", "aac")
                if (clipDurationMs > 0L) args += listOf("-t", "%.3f".format(java.util.Locale.US, clipDurationMs / 1000.0 / safeSpeed))
                args += listOf("-movflags", "+faststart", "-f", "mp4", outputVideo.absolutePath)
                val subtitleSession = FFmpegKit.executeWithArguments(args.toTypedArray())
                check(ReturnCode.isSuccess(subtitleSession.returnCode)) {
                    "FFmpeg không thể xuất video phụ đề: ${subtitleSession.failStackTrace ?: subtitleSession.allLogsAsString}"
                }
                check(outputVideo.isFile && outputVideo.length() > 1024L) {
                    "Tệp video xuất ra không hợp lệ."
                }
                context.contentResolver.openOutputStream(outputUri, "w")?.use { output ->
                    outputVideo.inputStream().use { input -> input.copyTo(output) }
                } ?: error("Không thể ghi video vào vị trí đã chọn.")
                return@withContext
            }

            val audioFiles = voiceCues.mapIndexed { index, cue ->
                val source = File(requireNotNull(cue.voiceAudioPath))
                check(source.isFile && source.length() > 44L) {
                    "Không tìm thấy tệp giọng đọc của đoạn ${index + 1}."
                }
                source
            }

            val baseArgs = mutableListOf<String>()
            baseArgs += listOf("-y")
            if (safeTrimStart > 0L) baseArgs += listOf("-ss", "%.3f".format(java.util.Locale.US, safeTrimStart / 1000.0))
            baseArgs += listOf("-i", inputVideo.absolutePath)

            audioFiles.forEach { baseArgs += listOf("-i", it.absolutePath) }
            if (hasSubtitles && !burnInSubtitles) {
                subtitleFile.writeText(SrtCodec.format(exportCues, useTranslation = true), Charsets.UTF_8)
                baseArgs += listOf("-i", subtitleFile.absolutePath)
            } else if (hasSubtitles) {
                subtitleFile.writeText(SrtCodec.format(cues, useTranslation = true), Charsets.UTF_8)
            }

            val logoInputIndex = 1 + audioFiles.size + if (hasSubtitles && !burnInSubtitles) 1 else 0
            if (hasLogo) baseArgs += listOf("-i", logoFile.absolutePath)

            fun buildArguments(includeOriginalAudio: Boolean): List<String> {
                val filters = mutableListOf<String>()
                var videoInput = "[0:v]"
                if (hasSubtitles && burnInSubtitles) {
                    val escapedSubtitlePath = subtitleFile.absolutePath
                        .replace("\\\\", "\\\\\\\\")
                        .replace(":", "\\\\:")
                        .replace("'", "\\\\'")
                    val nextLabel = if (hasOverlayText || hasLogo || hasVideoEffects) "[vsub]" else "[vout]"
                    filters += "$videoInput subtitles=filename='$escapedSubtitlePath':" +
                        "force_style='FontName=Arial,FontSize=22,PrimaryColour=&H00FFFFFF," +
                        "OutlineColour=&H00000000,BorderStyle=1,Outline=2,Shadow=1," +
                        "Alignment=2,MarginV=32'$nextLabel"
                    videoInput = nextLabel
                }
                if (safeBlur > 0 || maskEnabled) {
                    val effectParts = mutableListOf<String>()
                    if (safeBlur > 0) effectParts += "boxblur=$safeBlur:2"
                    if (maskEnabled) effectParts += "drawbox=x=iw*$safeMaskX/100:y=ih*$safeMaskY/100:w=iw*$safeMaskWidth/100:h=ih*$safeMaskHeight/100:color=black@0.88:t=fill"
                    val nextEffect = if (hasOverlayText || hasLogo || hasTransformEffects) "[veffect]" else "[vout]"
                    filters += "$videoInput${effectParts.joinToString(",")}$nextEffect"
                    videoInput = nextEffect
                }
                val transformFilters = mutableListOf<String>()
                if (safeSpeed != 1f) transformFilters += "setpts=PTS/${safeSpeed}"
                if (safeVideoFade > 0L) transformFilters += "fade=t=in:st=0:d=${safeVideoFade / 1000.0}"
                when (safeRotation) {
                    90 -> transformFilters += "transpose=1"
                    180 -> transformFilters += "hflip,vflip"
                    270 -> transformFilters += "transpose=2"
                }
                when (cropRatio) {
                    "16:9" -> transformFilters += "crop='min(iw,ih*16/9)':'min(ih,iw*9/16)'"
                    "9:16" -> transformFilters += "crop='min(iw,ih*9/16)':'min(ih,iw*16/9)'"
                    "1:1" -> transformFilters += "crop='min(iw,ih)':'min(iw,ih)'"
                }
                if (flipHorizontal) transformFilters += "hflip"
                if (flipVertical) transformFilters += "vflip"
                if (safeBrightness != 0f || safeContrast != 1f || safeSaturation != 1f) transformFilters += "eq=brightness=$safeBrightness:contrast=$safeContrast:saturation=$safeSaturation"
                if (transformFilters.isNotEmpty()) {
                    val nextTransform = if (hasOverlayText || hasLogo) "[vtransform]" else "[vout]"
                    filters += "$videoInput${transformFilters.joinToString(",")}$nextTransform"
                    videoInput = nextTransform
                }
                if (hasOverlayText) {
                    overlayTextFile.writeText(overlayText.trim(), Charsets.UTF_8)
                    val textPath = overlayTextFile.absolutePath
                        .replace("\\\\", "\\\\\\\\")
                        .replace(":", "\\\\:")
                        .replace("'", "\\\\'")
                    val y = when (overlayPosition) { "top" -> "40"; "middle" -> "(h-th)/2"; else -> "h-th-50" }
                    val x = when (safeTextAlignment) { "left" -> "40"; "right" -> "w-text_w-40"; else -> "(w-text_w)/2" }
                    val textOutput = if (hasLogo) "[vtext]" else "[vout]"
                    filters += "$videoInput drawtext=fontfile=/system/fonts/Roboto-Regular.ttf:" +
                        "textfile='$textPath':fontcolor=$safeTextColor:fontsize=$safeTextSize:borderw=3:" +
                        "bordercolor=black:x=$x:y=$y$textOutput"
                    videoInput = textOutput
                }
                if (hasLogo) {
                    filters += "[$logoInputIndex:v]scale=$safeLogoWidth:-1,colorchannelmixer=aa=$safeLogoOpacity[logo]"
                    filters += "$videoInput[logo]overlay=$logoX:$logoY[vout]"
                }
                voiceCues.forEachIndexed { index, cue ->
                    val trimOffset = (safeTrimStart - cue.startMs).coerceAtLeast(0L)
                    val delay = ((cue.startMs - safeTrimStart).coerceAtLeast(0L) / safeSpeed).toLong()
                    val voiceFilters = mutableListOf<String>()
                    if (trimOffset > 0L) voiceFilters += "atrim=start=${trimOffset / 1000.0},asetpts=PTS-STARTPTS"
                    if (safeSpeed != 1f) voiceFilters += "atempo=$safeSpeed"
                    if (safeVoiceVolume != 100) voiceFilters += "volume=${safeVoiceVolume / 100f}"
                    voiceFilters += "adelay=$delay|$delay"
                    filters += "[${index + 1}:a]${voiceFilters.joinToString(",")}[dub$index]"
                }

                val dubbedInputs = voiceCues.indices.joinToString("") { "[dub$it]" }
                if (includeOriginalAudio) {
                    val originalFilters = mutableListOf<String>("volume=${safeVolume / 100f}")
                    if (safeSpeed != 1f) originalFilters += "atempo=$safeSpeed"
                    filters += "[0:a]${originalFilters.joinToString(",")}[original]"
                    filters += "[original]$dubbedInputs" +
                        "amix=inputs=${voiceCues.size + 1}:duration=longest:dropout_transition=0:normalize=0[amixed]"
                    if (safeAudioFade > 0L) filters += "[amixed]afade=t=in:st=0:d=${safeAudioFade / 1000.0}[aout]" else filters += "[amixed]anull[aout]"
                } else {
                    filters += dubbedInputs +
                        "amix=inputs=${voiceCues.size}:duration=longest:dropout_transition=0:normalize=0[amixed]"
                    if (safeAudioFade > 0L) filters += "[amixed]afade=t=in:st=0:d=${safeAudioFade / 1000.0}[aout]" else filters += "[amixed]anull[aout]"
                }

                val outputArgs = mutableListOf(
                    "-filter_complex", filters.joinToString(";"),
                    "-map", if ((hasSubtitles && burnInSubtitles) || hasOverlayText || hasLogo || hasVideoEffects) "[vout]" else "0:v:0",
                    "-map", "[aout]",
                    "-c:v", if ((hasSubtitles && burnInSubtitles) || hasOverlayText || hasLogo || hasVideoEffects) "libx264" else "copy"
                )
                if ((hasSubtitles && burnInSubtitles) || hasOverlayText || hasLogo || hasVideoEffects) {
                    outputArgs += listOf("-preset", "ultrafast", "-crf", "23", "-pix_fmt", "yuv420p")
                }
                outputArgs += listOf(
                    "-c:a", "aac",
                    "-b:a", "192k"
                )
                if (hasSubtitles && !burnInSubtitles) {
                    outputArgs += listOf("-map", "${audioFiles.size + 1}:s:0", "-c:s", "mov_text")
                }
                if (clipDurationMs > 0L) outputArgs += listOf("-t", "%.3f".format(java.util.Locale.US, clipDurationMs / 1000.0 / safeSpeed))
                outputArgs += listOf(
                    "-movflags", "+faststart",
                    "-f", "mp4",
                    outputVideo.absolutePath
                )
                return baseArgs + outputArgs
            }

            var session = FFmpegKit.executeWithArguments(buildArguments(includeOriginalAudio = true).toTypedArray())
            if (!ReturnCode.isSuccess(session.returnCode)) {
                val logs = session.allLogsAsString.orEmpty()
                val noSourceAudio = logs.contains("matches no streams", ignoreCase = true) ||
                    logs.contains("Stream specifier ':a' in filtergraph", ignoreCase = true)
                if (!noSourceAudio) {
                    error("FFmpeg không thể ghép giọng đọc: ${session.failStackTrace ?: logs}")
                }
                outputVideo.delete()
                session = FFmpegKit.executeWithArguments(buildArguments(includeOriginalAudio = false).toTypedArray())
            }
            check(ReturnCode.isSuccess(session.returnCode)) {
                "FFmpeg không thể xuất video: ${session.failStackTrace ?: session.allLogsAsString}"
            }
            check(outputVideo.isFile && outputVideo.length() > 1024L) {
                "Tệp video xuất ra không hợp lệ."
            }

            context.contentResolver.openOutputStream(outputUri, "w")?.use { output ->
                outputVideo.inputStream().use { input -> input.copyTo(output) }
            } ?: error("Không thể ghi video vào vị trí đã chọn.")
        } finally {
            inputVideo.delete()
            outputVideo.delete()
            subtitleFile.delete()
            overlayTextFile.delete()
            logoFile.delete()
        }
    }
}
