package com.contentautomation.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight LUNO adapter for FilmCraft's timeline geometry:
 * ruler ticks, clip range, trim handles and a movable playhead.
 * The native FilmCraft Timeline requires TimelineInfo/EditorController from its Rust engine;
 * this view intentionally operates on the current single-source temporary edit session.
 */
@Composable
internal fun FilmCraftTimelineView(
    durationMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    playheadMs: Long,
    onPlayheadChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val duration = durationMs.coerceAtLeast(1L)
    val start = trimStartMs.coerceIn(0L, duration)
    val end = trimEndMs.coerceIn(start, duration)
    val seek: (Float, Float) -> Unit = { x, width ->
        if (width > 0f) onPlayheadChange((x.coerceIn(0f, width) / width * duration).toLong().coerceIn(0L, duration))
    }
    Canvas(
        modifier = modifier
            .pointerInput(duration) {
                detectTapGestures { seek(it.x, size.width.toFloat()) }
            }
            .pointerInput(duration) {
                detectDragGestures { change, _ ->
                    change.consume()
                    seek(change.position.x, size.width.toFloat())
                }
            }
            .fillMaxSize()
    ) {
        val w = size.width
        if (w <= 0f) return@Canvas
        val density = this.density
        val rulerY = 19.dp.toPx()
        val trackTop = 34.dp.toPx()
        val trackHeight = 38.dp.toPx()
        val pxPerSecond = w / (duration.toFloat() / 1000f).coerceAtLeast(0.001f)
        val stepSeconds = when {
            pxPerSecond >= 90f -> 1
            pxPerSecond >= 38f -> 2
            pxPerSecond >= 18f -> 5
            pxPerSecond >= 8f -> 10
            else -> 30
        }
        var second = 0L
        while (second * 1000L <= duration) {
            val x = (second * 1000f / duration.toFloat()) * w
            val major = second % (stepSeconds * 2L) == 0L
            drawLine(
                color = if (major) Color(0xFF9BA8BA) else Color(0xFF596273),
                start = Offset(x, rulerY - if (major) 8.dp.toPx() else 4.dp.toPx()),
                end = Offset(x, rulerY + 3.dp.toPx()),
                strokeWidth = if (major) 1.4.dp.toPx() else 1.dp.toPx()
            )
            second += stepSeconds.toLong()
        }
        drawRoundRect(
            color = Color(0xFF252B36),
            topLeft = Offset(0f, trackTop),
            size = Size(w, trackHeight),
            cornerRadius = CornerRadius(8.dp.toPx())
        )
        val left = start.toFloat() / duration.toFloat() * w
        val right = end.toFloat() / duration.toFloat() * w
        if (right > left) {
            drawRoundRect(
                color = Color(0xFF315D91),
                topLeft = Offset(left, trackTop),
                size = Size(max(2f, right - left), trackHeight),
                cornerRadius = CornerRadius(7.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF9CC7FF),
                topLeft = Offset(left, trackTop),
                size = Size(min(5.dp.toPx(), max(2f, right - left)), trackHeight),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF9CC7FF),
                topLeft = Offset(max(left, right - 5.dp.toPx()), trackTop),
                size = Size(min(5.dp.toPx(), max(2f, right - left)), trackHeight),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
        }
        val headX = playheadMs.coerceIn(0L, duration).toFloat() / duration.toFloat() * w
        drawLine(
            color = Color(0xFFFFD166),
            start = Offset(headX, 3.dp.toPx()),
            end = Offset(headX, trackTop + trackHeight + 5.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )
        drawCircle(Color(0xFFFFD166), radius = 4.dp.toPx(), center = Offset(headX, 5.dp.toPx()))
    }
}
