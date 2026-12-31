package com.contentautomation.ui.screens

import com.contentautomation.video.FfmpegKitCompatibility

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import java.util.concurrent.atomic.AtomicReference

/** Local FFmpeg render stage. It does not create or replace MuChi API configuration. */
internal object EditorRenderProcessor {
    suspend fun render(
        source: File,
        output: File,
        music: File?,
        logo: File?,
        blur: Boolean,
        musicVolume: Float = 0.25f,
        subtitleText: String = "",
        logoScale: Float = 0.20f,
        logoX: Float = 0.90f,
        logoY: Float = 0.90f,
        blurX: Float = 0.25f,
        blurY: Float = 0.25f,
        blurWidth: Float = 0.40f,
        blurHeight: Float = 0.30f,
        blurStrength: Float = 10f
    ) = withContext(Dispatchers.IO) {
        FfmpegKitCompatibility.requireSupported()
        require(source.exists() && source.length() > 0L) { "Không tìm thấy video nguồn." }
        require(music == null || (music.exists() && music.length() > 0L)) { "Tệp nhạc không hợp lệ." }
        require(logo == null || (logo.exists() && logo.length() > 0L)) { "Tệp logo không hợp lệ." }
        require(musicVolume in 0f..2f) { "Âm lượng nhạc phải nằm trong khoảng 0–200%." }
        require(logoScale in 0.10f..0.50f) { "Kích thước logo không hợp lệ." }
        require(logoX in 0f..1f && logoY in 0f..1f) { "Vị trí logo không hợp lệ." }
        require(blurX in 0f..1f && blurY in 0f..1f) { "Vị trí vùng làm mờ không hợp lệ." }
        require(blurWidth in 0.10f..0.90f && blurHeight in 0.10f..0.90f) { "Kích thước vùng làm mờ không hợp lệ." }
        require(blurStrength in 2f..20f) { "Độ mạnh làm mờ không hợp lệ." }
        // Never delete an input file if a caller accidentally reuses it as output.
        val outputPath = output.canonicalFile
        require(outputPath != source.canonicalFile) {
            "Tệp xuất không được trùng với video nguồn."
        }
        require(music == null || outputPath != music.canonicalFile) {
            "Tệp xuất không được trùng với tệp nhạc."
        }
        require(logo == null || outputPath != logo.canonicalFile) {
            "Tệp xuất không được trùng với tệp logo."
        }
        val sourceInfo = FFprobeKit.getMediaInformation(source.absolutePath).mediaInformation
            ?: error("Không đọc được thông tin video nguồn.")
        val durationSeconds = sourceInfo.duration?.toDoubleOrNull()
            ?: error("Không xác định được thời lượng video nguồn.")
        val sourceHasAudio = sourceInfo.streams?.any { it.type == "audio" } == true
        if (music != null) {
            val musicInfo = FFprobeKit.getMediaInformation(music.absolutePath).mediaInformation
                ?: error("Không đọc được thông tin tệp nhạc.")
            require(musicInfo.streams?.any { it.type == "audio" } == true) {
                "Tệp nhạc không chứa luồng âm thanh hợp lệ."
            }
        }
        require(durationSeconds.isFinite() && durationSeconds > 0.0) {
            "Thời lượng video nguồn không hợp lệ."
        }
        val outputDirectory = output.parentFile
        require(outputDirectory == null || (outputDirectory.exists() || outputDirectory.mkdirs())) {
            "Không thể tạo thư mục lưu video."
        }
        require(outputDirectory == null || outputDirectory.isDirectory) {
            "Đường dẫn lưu video không phải thư mục hợp lệ."
        }
        require(outputDirectory == null || outputDirectory.canWrite()) {
            "Không có quyền ghi vào thư mục lưu video."
        }
        fun quoteArgument(value: String) = "'" + value.replace("'", "'\\''") + "'"
        fun quote(file: File) = quoteArgument(file.absolutePath)
        // Apply the input rotation matrix to the actual frames during export.
        // Clear the output rotation tag so players do not rotate the frames twice.
        val command = StringBuilder("-y -autorotate -i ${quote(source)}")
        if (music != null) command.append(" -i ${quote(music)}")
        if (logo != null) command.append(" -i ${quote(logo)}")

        var subtitleTempFile: File? = null
        val filters = mutableListOf<String>()
        var videoLabel: String? = null
        var currentVideo = "0:v"
        if (blur) {
            val blurInput = if (currentVideo == "0:v") "[0:v]" else "[$currentVideo]"
            filters += "$blurInput" +
                "split[blurBase][blurSource];" +
                "[blurSource]crop=w='max(2,trunc(iw*$blurWidth/2)*2)':" +
                "h='max(2,trunc(ih*$blurHeight/2)*2)':" +
                "x='(iw-ow)*$blurX':y='(ih-oh)*$blurY'," +
                "boxblur=$blurStrength:1[blurPatch];" +
                "[blurBase][blurPatch]overlay=x=(W-w)*$blurX:y=(H-h)*$blurY[blurred]"
            currentVideo = "blurred"
        }
        if (logo != null) {
            val logoIndex = if (music != null) 2 else 1
            filters += "[$logoIndex:v][$currentVideo]scale2ref=w=main_w*$logoScale:h=-1[scaledlogo][logoBase]"
            filters += "[logoBase][scaledlogo]overlay=x=(W-w)*$logoX:y=(H-h)*$logoY:format=auto[withlogo]"
            currentVideo = "withlogo"
        }
        if (blur || logo != null) videoLabel = currentVideo

        val cleanedSubtitle = subtitleText.trim()
        if (cleanedSubtitle.isNotBlank()) {
            // Keep generated subtitles inside even very short clips (< 1 second).
            val endMs = (durationSeconds * 1000.0).toLong().coerceAtLeast(1L)
            fun stamp(ms: Long): String {
                val safe = ms.coerceAtLeast(0L)
                val hours = safe / 3_600_000L
                val minutes = (safe / 60_000L) % 60L
                val seconds = (safe / 1_000L) % 60L
                val millis = safe % 1_000L
                return "%02d:%02d:%02d,%03d".format(hours, minutes, seconds, millis)
            }
            val subtitleBody = cleanedSubtitle.replace("\r\n", "\n").replace("\r", "\n").replace("\uFEFF", "").trim()
            val hasTimedCues = subtitleBody.contains("-->")
            if (hasTimedCues) {
                val blocks = subtitleBody.split(Regex("\\n[ \\t]*\\n"))
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                require(blocks.isNotEmpty()) { "Tệp SRT không có đoạn phụ đề." }
                val timestampPattern = Regex(
                    """^(\d{2}):(\d{2}):(\d{2})[,.](\d{3})[ \t]+-->[ \t]+(\d{2}):(\d{2}):(\d{2})[,.](\d{3})(?:[ \t]+.*)?$"""
                )
                fun parseTimestamp(match: MatchResult, offset: Int): Long {
                    val hours = match.groupValues[offset].toLong()
                    val minutes = match.groupValues[offset + 1].toLong()
                    val seconds = match.groupValues[offset + 2].toLong()
                    val millis = match.groupValues[offset + 3].toLong()
                    require(minutes < 60L && seconds < 60L) { "Mốc thời gian SRT không hợp lệ." }
                    return hours * 3_600_000L + minutes * 60_000L + seconds * 1_000L + millis
                }
                var previousStartMs = -1L
                val videoDurationMs = durationSeconds * 1000.0
                blocks.forEachIndexed { index, block ->
                    val lines = block.lines()
                    val cueNumber = lines.firstOrNull()?.trim()?.toIntOrNull()
                    require(lines.size >= 3 && cueNumber != null && cueNumber > 0) {
                        "Đoạn SRT số ${index + 1} thiếu số thứ tự hợp lệ hoặc nội dung."
                    }
                    val match = timestampPattern.matchEntire(lines[1].trim())
                        ?: error("Mốc thời gian ở đoạn SRT số ${index + 1} không đúng định dạng.")
                    val start = parseTimestamp(match, 1)
                    val end = parseTimestamp(match, 5)
                    require(end > start) {
                        "Thời gian kết thúc phải sau thời gian bắt đầu ở đoạn SRT số ${index + 1}."
                    }
                    require(start >= previousStartMs) {
                        "Các đoạn SRT phải được sắp xếp theo thời gian bắt đầu (lỗi ở đoạn số ${index + 1})."
                    }
                    require(end.toDouble() <= videoDurationMs + 0.5) {
                        "Đoạn SRT số ${index + 1} kết thúc sau thời lượng video."
                    }
                    require(lines.drop(2).any { it.isNotBlank() }) {
                        "Đoạn SRT số ${index + 1} không có nội dung."
                    }
                    previousStartMs = start
                }
            }
            val srtContent = if (hasTimedCues) {
                subtitleBody
            } else {
                "1\n${stamp(0)} --> ${stamp(endMs)}\n$subtitleBody"
            }
            val subtitleFile = File.createTempFile(
                "muchi-editor-subtitle-",
                ".srt",
                output.absoluteFile.parentFile
            )
            subtitleTempFile = subtitleFile
            try {
                subtitleFile.writeText(srtContent + "\n", Charsets.UTF_8)
            } catch (error: Exception) {
                subtitleFile.delete()
                subtitleTempFile = null
                throw error
            }
            // Escape filter-graph delimiters as well as shell quoting. A valid
            // file path may contain commas, brackets or semicolons.
            val subtitlePath = subtitleFile.absolutePath
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace(":", "\\:")
                .replace(",", "\\,")
                .replace("[", "\\[")
                .replace("]", "\\]")
                .replace(";", "\\;")
            val inputLabel = if (videoLabel == null) "[0:v]" else "[$videoLabel]"
            filters += "${inputLabel}subtitles='$subtitlePath':force_style='FontSize=22,PrimaryColour=&H00FFFFFF,OutlineColour=&H00000000,BorderStyle=1,Outline=2,Alignment=2,MarginV=28'[withsubtitles]"
            videoLabel = "withsubtitles"
        }

        if (music != null && sourceHasAudio) {
            filters += "[0:a:0]volume=1.0[originalAudio]"
            filters += "[1:a:0]volume=$musicVolume[musicAudio]"
            // Keep whichever input lasts longer, then pad silence if both end
            // before the video. The output -t option caps this at video duration.
            filters += "[originalAudio][musicAudio]amix=inputs=2:duration=longest:dropout_transition=2,apad[mixedAudio]"
        }

        if (filters.isNotEmpty()) {
            command.append(" -filter_complex ").append(quoteArgument(filters.joinToString(";")))
        }
        if (videoLabel != null) command.append(" -map '[$videoLabel]'")
        else command.append(" -map 0:v:0")

        when {
            music == null -> command.append(" -map 0:a:0?")
            sourceHasAudio -> command.append(" -map '[mixedAudio]'")
            else -> {
                // Pad a short background track with silence so -shortest is
                // governed by the video duration, not the music duration.
                command.append(" -map 1:a:0 -af apad")
            }
        }
        val baseCommand = command.toString()
        // Create the render temp file only after all subtitle and filter validation
        // has completed, so invalid input cannot leave an orphaned empty MP4.
        val renderOutput = File.createTempFile(
            "${output.nameWithoutExtension}.render-",
            ".mp4",
            output.absoluteFile.parentFile
        )
        // Bound the output by the source video's duration. Do not use -shortest:
        // an early-ending source audio stream must not truncate the video.
        suspend fun executeExport(videoEncoderOptions: String) =
            suspendCancellableCoroutine { continuation ->
                val sessionRef = AtomicReference<com.arthenica.ffmpegkit.FFmpegSession?>(null)
                val commandLine =
                    "$baseCommand $videoEncoderOptions -c:a aac -b:a 192k -t $durationSeconds -metadata:s:v:0 rotate=0 -movflags +faststart ${quote(renderOutput)}"
                val session = FFmpegKit.executeAsync(commandLine) { completedSession ->
                    if (continuation.isActive) continuation.resume(completedSession)
                }
                sessionRef.set(session)
                continuation.invokeOnCancellation {
                    sessionRef.get()?.let { activeSession ->
                        runCatching { FFmpegKit.cancel(activeSession.sessionId) }
                    }
                }
                if (!continuation.isActive) {
                    runCatching { FFmpegKit.cancel(session.sessionId) }
                }
            }

        fun hasUsableVideo(file: File): Boolean {
            if (!file.isFile || file.length() <= 0L) return false
            return runCatching {
                val info = FFprobeKit.getMediaInformation(file.absolutePath).mediaInformation
                    ?: return@runCatching false
                val videoStream = info.streams?.any { it.type == "video" } == true
                val renderedDuration = info.duration?.toDoubleOrNull()
                videoStream && renderedDuration != null &&
                    renderedDuration.isFinite() && renderedDuration > 0.0
            }.getOrDefault(false)
        }

        try {
            // Render to a unique temporary file so a failed export never destroys
            // the previous successful output at the destination path. The async
            // session is cancelled when the calling coroutine is cancelled.
            var session = executeExport("-c:v h264_mediacodec -b:v 4M")
            if (!ReturnCode.isSuccess(session.returnCode) || !hasUsableVideo(renderOutput)) {
                renderOutput.delete()
                session = executeExport("-c:v mpeg4 -q:v 3")
            }

            check(ReturnCode.isSuccess(session.returnCode) && hasUsableVideo(renderOutput)) {
                "Xuất video thất bại: ${(session.failStackTrace ?: session.allLogsAsString).take(500)}"
            }
            runCatching {
                Files.move(
                    renderOutput.toPath(),
                    outputPath.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            }.recoverCatching {
                Files.move(
                    renderOutput.toPath(),
                    outputPath.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
            }.getOrThrow()
            subtitleTempFile?.delete()
        } finally {
            // Also clean up on coroutine cancellation and unexpected failures.
            renderOutput.delete()
            subtitleTempFile?.delete()
        }
    }
}
