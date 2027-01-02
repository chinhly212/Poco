package com.contentautomation.ui.screens

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File

/** Local FFmpeg render stage. It does not create or replace MuChi API configuration. */
internal object EditorRenderProcessor {
    fun render(
        source: File,
        output: File,
        music: File?,
        logo: File?,
        blur: Boolean
    ) {
        require(source.exists() && source.length() > 0L) { "Không tìm thấy video nguồn." }
        require(music == null || (music.exists() && music.length() > 0L)) { "Tệp nhạc không hợp lệ." }
        require(logo == null || (logo.exists() && logo.length() > 0L)) { "Tệp logo không hợp lệ." }
        output.parentFile?.mkdirs()
        output.delete()

        fun quote(file: File) = "'" + file.absolutePath.replace("'", "'\\''") + "'"
        val command = StringBuilder("-y -i ${quote(source)}")
        if (music != null) {
            // Loop the background track so a short music file never truncates the video.
            // -shortest below then ends the render at the source video duration.
            command.append(" -stream_loop -1 -i ${quote(music)}")
        }
        if (logo != null) command.append(" -i ${quote(logo)}")

        val filters = mutableListOf<String>()
        var videoLabel = "0:v"
        if (blur) {
            filters += "[0:v]boxblur=10:1[blurred]"
            videoLabel = "blurred"
        }
        if (logo != null) {
            val logoIndex = if (music != null) 2 else 1
            filters += "[$videoLabel][$logoIndex:v]overlay=W-w-24:H-h-24:format=auto[withlogo]"
            videoLabel = "withlogo"
        }
        if (filters.isNotEmpty()) {
            command.append(" -filter_complex ").append("'").append(filters.joinToString(";")).append("'")
            command.append(" -map ").append("'[$videoLabel]'")
        } else {
            command.append(" -map 0:v:0")
        }
        if (music != null) {
            // Music is used as the exported audio track; this also works when the source has no audio.
            command.append(" -map 1:a:0 -c:a aac -b:a 192k")
        } else {
            // Preserve source audio when present. apad prevents a short source-audio
            // stream from making -shortest truncate the video prematurely.
            command.append(" -map 0:a? -af apad")
        }
        command.append(" -c:v libx264 -preset ultrafast -crf 23 -movflags +faststart -shortest ")
            .append(quote(output))
        val session = FFmpegKit.execute(command.toString())
        check(ReturnCode.isSuccess(session.returnCode) && output.exists() && output.length() > 0L) {
            "Xuất video thất bại: ${(session.failStackTrace ?: session.allLogsAsString).take(500)}"
        }
    }
}
