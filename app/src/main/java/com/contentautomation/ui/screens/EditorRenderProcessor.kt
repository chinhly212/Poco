package com.contentautomation.ui.screens

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Local FFmpeg render stage. It does not create or replace MuChi API configuration. */
internal object EditorRenderProcessor {
    suspend fun render(
        source: File,
        output: File,
        music: File?,
        logo: File?,
        blur: Boolean,
        musicVolume: Float = 0.25f
    ) = withContext(Dispatchers.IO) {
        require(source.exists() && source.length() > 0L) { "Không tìm thấy video nguồn." }
        require(music == null || (music.exists() && music.length() > 0L)) { "Tệp nhạc không hợp lệ." }
        require(logo == null || (logo.exists() && logo.length() > 0L)) { "Tệp logo không hợp lệ." }
        require(musicVolume in 0f..2f) { "Âm lượng nhạc phải nằm trong khoảng 0–200%." }
        output.parentFile?.mkdirs()
        output.delete()

        fun quote(file: File) = "'" + file.absolutePath.replace("'", "'\\''") + "'"
        val command = StringBuilder("-y -i ${quote(source)}")
        if (music != null) command.append(" -i ${quote(music)}")
        if (logo != null) command.append(" -i ${quote(logo)}")

        val filters = mutableListOf<String>()
        var videoLabel: String? = null
        var currentVideo = "0:v"
        if (blur) {
            filters += "[0:v]boxblur=10:1[blurred]"
            currentVideo = "blurred"
        }
        if (logo != null) {
            val logoIndex = if (music != null) 2 else 1
            val inputLabel = if (currentVideo == "0:v") "[0:v]" else "[$currentVideo]"
            filters += "${inputLabel}[$logoIndex:v]overlay=W-w-24:H-h-24:format=auto[withlogo]"
            currentVideo = "withlogo"
        }
        if (blur || logo != null) videoLabel = currentVideo

        val sourceHasAudio = if (music != null) {
            FFprobeKit.getMediaInformation(source.absolutePath)
                .mediaInformation?.streams?.any { it.type == "audio" } == true
        } else false

        if (music != null && sourceHasAudio) {
            filters += "[0:a:0]volume=1.0[originalAudio]"
            filters += "[1:a:0]volume=$musicVolume[musicAudio]"
            filters += "[originalAudio][musicAudio]amix=inputs=2:duration=first:dropout_transition=2[mixedAudio]"
        }

        if (filters.isNotEmpty()) {
            command.append(" -filter_complex '").append(filters.joinToString(";")).append("'")
        }
        if (videoLabel != null) command.append(" -map '[$videoLabel]'")
        else command.append(" -map 0:v:0")

        when {
            music == null -> command.append(" -map 0:a?")
            sourceHasAudio -> command.append(" -map '[mixedAudio]'")
            else -> command.append(" -map 1:a:0")
        }
        command.append(" -c:v libx264 -preset ultrafast -crf 23 -c:a aac -b:a 192k -movflags +faststart -shortest ")
            .append(quote(output))

        val session = FFmpegKit.execute(command.toString())
        check(ReturnCode.isSuccess(session.returnCode) && output.exists() && output.length() > 0L) {
            output.delete()
            "Xuất video thất bại: ${(session.failStackTrace ?: session.allLogsAsString).take(500)}"
        }
    }
}
