package com.contentautomation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Temporary multi-lane timeline presentation; all rows belong to the current editor session. */
@Composable
internal fun EditorTrackLanes(
    videoClipCount: Int,
    audioTrackName: String?,
    textTrackContent: String,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        TrackLane(
            title = "VIDEO",
            detail = if (videoClipCount == 0) "Chưa có clip" else "$videoClipCount đoạn video",
            color = Color(0xFF315D91)
        )
        TrackLane(
            title = "AUDIO",
            detail = audioTrackName ?: "Chưa thêm track âm thanh",
            color = Color(0xFF287A68)
        )
        TrackLane(
            title = "TEXT",
            detail = textTrackContent.takeIf { it.isNotBlank() } ?: "Chưa có lớp văn bản",
            color = Color(0xFF8062A8)
        )
    }
}

@Composable
private fun TrackLane(title: String, detail: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().height(31.dp).background(Color(0xFF20232A), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = color, fontSize = 9.sp)
        Text(detail, color = Color(0xFFB8C0CC), fontSize = 10.sp, maxLines = 1)
    }
}
