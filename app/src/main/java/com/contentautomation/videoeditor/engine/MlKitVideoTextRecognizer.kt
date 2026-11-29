package com.contentautomation.videoeditor.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.contentautomation.videoeditor.domain.ProcessingProfile
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class MlKitVideoTextRecognizer : VideoTextRecognizer {
    override suspend fun capability(context: Context) = EngineCapability(
        id = "mlkit-video-ocr-latin-chinese",
        displayName = "ML Kit OCR (Latin/Vietnamese + Chinese)",
        available = true,
        onDevice = true,
        requiresNetwork = false
    )

    override suspend fun recognize(
        context: Context,
        videoUri: Uri,
        sampleIntervalMs: Long,
        profile: ProcessingProfile,
        sourceLanguage: String
    ): List<OcrSegment> = recognize(
        context, videoUri, sampleIntervalMs, profile, sourceLanguage, 0f, 0f, 1f, 1f
    )

    suspend fun recognize(
        context: Context,
        videoUri: Uri,
        sampleIntervalMs: Long,
        profile: ProcessingProfile,
        sourceLanguage: String,
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float,
        onProgress: suspend (Float) -> Unit = {}
    ): List<OcrSegment> {
        require(sampleIntervalMs > 0L) { "Khoảng lấy mẫu phải lớn hơn 0." }
        val language = sourceLanguage.trim().lowercase()
        val chineseOnly = language.contains("中文") || language.contains("chinese") || language.contains("trung") ||
            language == "zh" || language.startsWith("zh-")
        val latinOnly = language.contains("latin") || language.contains("việt") ||
            language.contains("vietnamese") || language == "vi" || language.startsWith("vi-")
        val recognizers = mutableListOf<TextRecognizer>()
        if (!chineseOnly) recognizers += TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        if (!latinOnly) recognizers += TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, videoUri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            if (durationMs <= 0L) return emptyList()

            val limits = when (profile) {
                ProcessingProfile.LOW_MEMORY -> 2500L to 900L
                ProcessingProfile.BALANCED -> 1500L to 1800L
                ProcessingProfile.PERFORMANCE -> 1000L to 3600L
            }
            val intervalMs = maxOf(sampleIntervalMs, limits.first, durationMs / limits.second)
            val segments = mutableListOf<OcrSegment>()
            var timeMs = 0L

            while (timeMs < durationMs) {
                val original = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
                if (original != null) {
                    val scaled = downscale(original, 1280)
                    val left = (cropLeft.coerceIn(0f, 0.98f) * scaled.width).toInt()
                    val top = (cropTop.coerceIn(0f, 0.98f) * scaled.height).toInt()
                    val right = (cropRight.coerceIn(0.02f, 1f) * scaled.width).toInt().coerceIn(left + 1, scaled.width)
                    val bottom = (cropBottom.coerceIn(0.02f, 1f) * scaled.height).toInt().coerceIn(top + 1, scaled.height)
                    val isFullFrame = left == 0 && top == 0 && right == scaled.width && bottom == scaled.height
                    val bitmap = if (isFullFrame) scaled else Bitmap.createBitmap(scaled, left, top, right - left, bottom - top)
                    try {
                        val image = InputImage.fromBitmap(bitmap, 0)
                        recognizers.forEach { recognizer ->
                            val result = recognizer.process(image).await()
                            result.textBlocks.forEach { block ->
                                val text = block.text.trim()
                                val bounds = block.boundingBox
                                if (text.isNotEmpty() && bounds != null) {
                                    segments += OcrSegment(
                                        startMs = timeMs,
                                        endMs = (timeMs + intervalMs).coerceAtMost(durationMs),
                                        text = text,
                                        left = ((bounds.left + left).toFloat() / scaled.width).coerceIn(0f, 1f),
                                        top = ((bounds.top + top).toFloat() / scaled.height).coerceIn(0f, 1f),
                                        right = ((bounds.right + left).toFloat() / scaled.width).coerceIn(0f, 1f),
                                        bottom = ((bounds.bottom + top).toFloat() / scaled.height).coerceIn(0f, 1f)
                                    )
                                }
                            }
                        }
                    } finally {
                        if (bitmap !== scaled) bitmap.recycle()
                        if (scaled !== original) scaled.recycle()
                        original.recycle()
                    }
                }
                timeMs += intervalMs
                onProgress((timeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f))
            }
            return mergeAdjacentDuplicates(segments.sortedBy { it.startMs })
        } finally {
            recognizers.forEach { it.close() }
            retriever.release()
        }
    }

    private fun downscale(source: Bitmap, maxDimension: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDimension) return source
        val scale = maxDimension.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun mergeAdjacentDuplicates(input: List<OcrSegment>): List<OcrSegment> {
        val output = mutableListOf<OcrSegment>()
        input.forEach { current ->
            // A repeated string in a different screen region is a different caption.
            // Match both text and geometry so separate labels are never collapsed.
            val matchIndex = output.indexOfLast { previous ->
                val sameText = previous.text.equals(current.text, ignoreCase = true)
                val nearInTime = current.startMs <= previous.endMs + 500L
                val left = max(previous.left, current.left)
                val top = max(previous.top, current.top)
                val right = minOf(previous.right, current.right)
                val bottom = minOf(previous.bottom, current.bottom)
                val intersection = max(0f, right - left) * max(0f, bottom - top)
                val areaA = max(0f, previous.right - previous.left) *
                    max(0f, previous.bottom - previous.top)
                val areaB = max(0f, current.right - current.left) *
                    max(0f, current.bottom - current.top)
                val union = areaA + areaB - intersection
                val iou = if (union > 0f) intersection / union else 0f
                val centerDistance = kotlin.math.hypot(
                    ((previous.left + previous.right) - (current.left + current.right)) / 2f,
                    ((previous.top + previous.bottom) - (current.top + current.bottom)) / 2f
                )
                sameText && nearInTime && (iou >= 0.35f || centerDistance <= 0.06f)
            }
            if (matchIndex >= 0) {
                val previous = output[matchIndex]
                output[matchIndex] = previous.copy(
                    endMs = max(previous.endMs, current.endMs),
                    left = minOf(previous.left, current.left),
                    top = minOf(previous.top, current.top),
                    right = max(previous.right, current.right),
                    bottom = max(previous.bottom, current.bottom)
                )
            } else output += current
        }
        return output.sortedBy { it.startMs }
    }
}
