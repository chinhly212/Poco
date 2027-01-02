package com.contentautomation.ui.screens

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.util.Locale

/** Local FFmpeg render stage with independently looped and mixed temporary audio tracks. */
internal object EditorRenderProcessor {
    fun render(
        source: File,
        output: File,
        musicTracks: List<File>,
        logo: File?,
        blur: Boolean,
        trimStartMs: Long = 0L,
        trimEndMs: Long? = null,
        musicVolume: Float = 1f,
        originalAudioVolume: Float = 1f,
        sourceHasAudio: Boolean = false
    ) {
        require(source.exists() && source.length() > 0L) { "Không tìm thấy video nguồn." }
        require(musicTracks.all { it.exists() && it.length() > 0L }) { "Có tệp nhạc không hợp lệ." }
        require(logo == null || (logo.exists() && logo.length() > 0L)) { "Tệp logo không hợp lệ." }
        require(trimStartMs >= 0L) { "Điểm bắt đầu không hợp lệ." }
        require(trimEndMs == null || trimEndMs > trimStartMs) { "Điểm kết thúc phải sau điểm bắt đầu." }
        require(musicVolume.isFinite() && musicVolume in 0f..2f) { "Âm lượng nhạc phải từ 0% đến 200%." }
        require(originalAudioVolume.isFinite() && originalAudioVolume in 0f..2f) { "Âm lượng âm thanh gốc phải từ 0% đến 200%." }
        output.parentFile?.mkdirs()
        output.delete()
        fun quote(file: File) = "'" + file.absolutePath.replace("'", "'\\''") + "'"
        val command = StringBuilder("-y")
        if (trimStartMs > 0L) command.append(" -ss ").append(String.format(Locale.US, "%.3f", trimStartMs / 1000.0))
        command.append(" -i ${quote(source)}")
        musicTracks.forEach { command.append(" -stream_loop -1 -i ${quote(it)}") }
        if (logo != null) command.append(" -i ${quote(logo)}")
        if (trimEndMs != null) command.append(" -t ").append(String.format(Locale.US, "%.3f", (trimEndMs - trimStartMs) / 1000.0))

        val filters = mutableListOf<String>()
        var videoLabel = "0:v"
        if (blur) {
            filters += "[0:v]boxblur=10:1[blurred]"
            videoLabel = "blurred"
        }
        if (logo != null) {
            val logoIndex = 1 + musicTracks.size
            filters += "[$videoLabel][$logoIndex:v]overlay=W-w-24:H-h-24:format=auto[withlogo]"
            videoLabel = "withlogo"
        }
        val audioLabels = mutableListOf<String>()
        val sourceGain = String.format(Locale.US, "%.2f", originalAudioVolume)
        val musicGain = String.format(Locale.US, "%.2f", musicVolume)
        if (sourceHasAudio) {
            filters += "[0:a]apad,volume=$sourceGain[original_audio]"
            audioLabels += "[original_audio]"
        }
        musicTracks.indices.forEach { index ->
            val label = "music_audio_$index"
            filters += "[${index + 1}:a]volume=$musicGain[$label]"
            audioLabels += "[$label]"
        }
        val hasMixedAudio = audioLabels.isNotEmpty()
        if (audioLabels.size > 1) {
            filters += audioLabels.joinToString("") + "amix=inputs=${audioLabels.size}:duration=longest:dropout_transition=2[mixed_audio]"
        }
        if (filters.isNotEmpty()) {
            command.append(" -filter_complex ").append("'").append(filters.joinToString(";")).append("'")
            command.append(" -map '[$videoLabel]'")
        } else {
            command.append(" -map 0:v:0")
        }
        when {
            audioLabels.size > 1 -> command.append(" -map '[mixed_audio]' -c:a aac -b:a 192k")
            audioLabels.size == 1 -> {
                val onlyLabel = audioLabels.first().removePrefix("[").removeSuffix("]")
                command.append(" -map '[$onlyLabel]' -c:a aac -b:a 192k")
            }
            else -> command.append(" -an")
        }
        command.append(" -c:v libx264 -preset ultrafast -crf 23 -movflags +faststart -shortest ")
            .append(quote(output))
        val session = FFmpegKit.execute(command.toString())
        check(ReturnCode.isSuccess(session.returnCode) && output.exists() && output.length() > 0L) {
            "Xuất video thất bại: ${(session.failStackTrace ?: session.allLogsAsString).take(500)}"
        }
    }
}
