package com.contentautomation.ui.screens

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.util.Locale

/** Concatenates temporary timeline slices, then uses the LUNO multi-track audio export pipeline. */
internal object EditorSegmentRenderProcessor {
    fun render(
        source: File,
        output: File,
        segments: List<EditorClipSegment>,
        musicTracks: List<File>,
        blur: Boolean,
        musicVolume: Float,
        originalAudioVolume: Float,
        sourceHasAudio: Boolean
    ) {
        require(segments.isNotEmpty()) { "Timeline không còn clip để xuất." }
        require(source.exists() && source.length() > 0L) { "Không tìm thấy video nguồn." }
        val joined = File(output.parentFile, "luno_timeline_joined.mp4")
        joined.delete()
        fun seconds(ms: Long) = String.format(Locale.US, "%.3f", ms / 1000.0)
        fun quote(file: File) = "'" + file.absolutePath.replace("'", "'\\''") + "'"
        val filters = mutableListOf<String>()
        if (segments.size > 1) {
            val videoOutputs = segments.indices.joinToString("") { "[vsrc$it]" }
            filters += "[0:v]split=${segments.size}$videoOutputs"
            if (sourceHasAudio) {
                val audioOutputs = segments.indices.joinToString("") { "[asrc$it]" }
                filters += "[0:a]asplit=${segments.size}$audioOutputs"
            }
        }
        segments.forEachIndexed { index, clip ->
            require(clip.sourceStartMs >= 0L && clip.sourceEndMs > clip.sourceStartMs) { "Đoạn clip không hợp lệ." }
            val videoInput = if (segments.size > 1) "[vsrc$index]" else "[0:v]"
            filters += "$videoInput" + "trim=start=${seconds(clip.sourceStartMs)}:end=${seconds(clip.sourceEndMs)},setpts=PTS-STARTPTS[v$index]"
            if (sourceHasAudio) {
                val audioInput = if (segments.size > 1) "[asrc$index]" else "[0:a]"
                filters += "$audioInput" + "atrim=start=${seconds(clip.sourceStartMs)}:end=${seconds(clip.sourceEndMs)},asetpts=PTS-STARTPTS[a$index]"
            }
        }
        val concatInputs = buildString {
            segments.indices.forEach { i ->
                append("[v$i]")
                if (sourceHasAudio) append("[a$i]")
            }
        }
        filters += concatInputs + "concat=n=${segments.size}:v=1:a=${if (sourceHasAudio) 1 else 0}[vout]" +
            if (sourceHasAudio) "[aout]" else ""
        val command = buildString {
            append("-y -i ${quote(source)} -filter_complex '${filters.joinToString(";")}' ")
            append("-map '[vout]' ")
            if (sourceHasAudio) append("-map '[aout]' -c:a aac -b:a 192k ")
            else append("-an ")
            append("-c:v libx264 -preset ultrafast -crf 23 -movflags +faststart ${quote(joined)}")
        }
        try {
            val session = FFmpegKit.execute(command)
            check(ReturnCode.isSuccess(session.returnCode) && joined.exists() && joined.length() > 0L) {
                "Không thể ghép các đoạn timeline: ${(session.failStackTrace ?: session.allLogsAsString).take(400)}"
            }
            EditorRenderProcessor.render(
                source = joined,
                output = output,
                musicTracks = musicTracks,
                logo = null,
                blur = blur,
                trimStartMs = 0L,
                trimEndMs = null,
                musicVolume = musicVolume,
                originalAudioVolume = originalAudioVolume,
                sourceHasAudio = sourceHasAudio
            )
        } finally {
            joined.delete()
        }
    }
}
