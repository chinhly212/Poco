package com.contentautomation.ui.screens

import java.util.concurrent.atomic.AtomicLong

/** A non-persistent slice of the currently selected source video. Times are source milliseconds. */
internal data class EditorClipSegment(
    val id: Long,
    val sourceStartMs: Long,
    val sourceEndMs: Long
) {
    val durationMs: Long get() = sourceEndMs - sourceStartMs
}

internal object EditorClipSegments {
    private val ids = AtomicLong(1L)

    fun single(durationMs: Long): List<EditorClipSegment> =
        if (durationMs > 0L) listOf(EditorClipSegment(ids.getAndIncrement(), 0L, durationMs)) else emptyList()

    fun split(segments: List<EditorClipSegment>, selectedId: Long?, playheadMs: Long): List<EditorClipSegment> {
        val index = segments.indexOfFirst { it.id == selectedId }
        if (index < 0) return segments
        val clip = segments[index]
        if (playheadMs <= clip.sourceStartMs || playheadMs >= clip.sourceEndMs) return segments
        return segments.toMutableList().apply {
            removeAt(index)
            add(index, EditorClipSegment(ids.getAndIncrement(), playheadMs, clip.sourceEndMs))
            add(index, EditorClipSegment(ids.getAndIncrement(), clip.sourceStartMs, playheadMs))
        }
    }

    fun delete(segments: List<EditorClipSegment>, selectedId: Long?): List<EditorClipSegment> =
        if (selectedId == null) segments else segments.filterNot { it.id == selectedId }
}
