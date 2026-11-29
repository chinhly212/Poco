package com.contentautomation.videoeditor.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.contentautomation.videoeditor.domain.ProcessingProfile
import com.paddle.ocr.EngineConfig
import com.paddle.ocr.PaddleOCR
import com.paddle.ocr.PaddleOCRConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/** PP-OCRv5 Mobile detection + Chinese recognition for video frames. */
class PaddleVideoTextRecognizer(
    private val modelManager: PaddleOcrModelManager = PaddleOcrModelManagerHolder.create()
) : VideoTextRecognizer {

    override suspend fun capability(context: Context) = EngineCapability(
        id = "paddle-ocrv5-mobile-chinese",
        displayName = "PP-OCRv5 Mobile Chinese",
        available = true,
        onDevice = true,
        requiresNetwork = true,
        modelSizeBytes = 22_000_000L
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
        cropBottom: Float
    ): List<OcrSegment> = withContext(Dispatchers.IO) {
        require(sampleIntervalMs > 0L) { "Khoảng lấy mẫu phải lớn hơn 0." }
        val files = modelManager.ensureModels()
        val threadCount = when (profile) {
            ProcessingProfile.LOW_MEMORY -> 2
            ProcessingProfile.BALANCED -> 4
            ProcessingProfile.PERFORMANCE -> 6
        }
        val ocr = PaddleOCR.createFromFiles(
            context = context,
            detModelFile = files.detection,
            recModelFile = files.recognition,
            recConfigFile = files.recognitionConfig,
            config = PaddleOCRConfig(recBatchSize = if (profile == ProcessingProfile.LOW_MEMORY) 1 else 4),
            engineConfig = EngineConfig(numThreads = threadCount)
        )
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, videoUri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            if (durationMs <= 0L) return@withContext emptyList()

            val frameLimit = when (profile) {
                ProcessingProfile.LOW_MEMORY -> 900L
                ProcessingProfile.BALANCED -> 1800L
                ProcessingProfile.PERFORMANCE -> 3600L
            }
            val minInterval = when (profile) {
                ProcessingProfile.LOW_MEMORY -> 2500L
                ProcessingProfile.BALANCED -> 1500L
                ProcessingProfile.PERFORMANCE -> 1000L
            }
            val intervalMs = maxOf(sampleIntervalMs, minInterval, durationMs / frameLimit)
            val output = mutableListOf<OcrSegment>()
            var timeMs = 0L

            while (timeMs < durationMs) {
                val original = retriever.getFrameAtTime(
                    timeMs * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST
                )
                if (original != null) {
                    val scaled = downscale(original, 1280)
                    val left = (cropLeft.coerceIn(0f, 0.98f) * scaled.width).toInt()
                    val top = (cropTop.coerceIn(0f, 0.98f) * scaled.height).toInt()
                    val right = (cropRight.coerceIn(0.02f, 1f) * scaled.width).toInt()
                        .coerceIn(left + 1, scaled.width)
                    val bottom = (cropBottom.coerceIn(0.02f, 1f) * scaled.height).toInt()
                        .coerceIn(top + 1, scaled.height)
                    val isFullFrame = left == 0 && top == 0 &&
                        right == scaled.width && bottom == scaled.height
                    val bitmap = if (isFullFrame) scaled else Bitmap.createBitmap(
                        scaled, left, top, right - left, bottom - top
                    )
                    try {
                        val result = ocr.recognize(bitmap)
                        result.results.forEach { item ->
                            val points = item.box.points
                            val minX = points.minOf { it.x }
                            val minY = points.minOf { it.y }
                            val maxX = points.maxOf { it.x }
                            val maxY = points.maxOf { it.y }
                            val text = item.text.trim()
                            if (text.isNotEmpty() && maxX > minX && maxY > minY) {
                                output += OcrSegment(
                                    startMs = timeMs,
                                    endMs = (timeMs + intervalMs).coerceAtMost(durationMs),
                                    text = text,
                                    left = ((minX + left) / scaled.width).coerceIn(0f, 1f),
                                    top = ((minY + top) / scaled.height).coerceIn(0f, 1f),
                                    right = ((maxX + left) / scaled.width).coerceIn(0f, 1f),
                                    bottom = ((maxY + top) / scaled.height).coerceIn(0f, 1f)
                                )
                            }
                        }
                    } finally {
                        if (bitmap !== scaled) bitmap.recycle()
                        if (scaled !== original) scaled.recycle()
                        original.recycle()
                    }
                }
                timeMs += intervalMs
            }
            mergeRepeatedLines(output)
        } finally {
            retriever.release()
            ocr.release()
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

    private fun mergeRepeatedLines(input: List<OcrSegment>): List<OcrSegment> {
        val output = mutableListOf<OcrSegment>()
        input.sortedBy { it.startMs }.forEach { current ->
            val previousIndex = output.indexOfLast { previous ->
                previous.text == current.text &&
                    current.startMs <= previous.endMs + 500L &&
                    kotlin.math.hypot(
                        ((previous.left + previous.right) - (current.left + current.right)) / 2f,
                        ((previous.top + previous.bottom) - (current.top + current.bottom)) / 2f
                    ) <= 0.06f
            }
            if (previousIndex >= 0) {
                val previous = output[previousIndex]
                output[previousIndex] = previous.copy(
                    endMs = max(previous.endMs, current.endMs),
                    left = min(previous.left, current.left),
                    top = min(previous.top, current.top),
                    right = max(previous.right, current.right),
                    bottom = max(previous.bottom, current.bottom)
                )
            } else output += current
        }
        return output
    }
}

/** Factory avoids retaining an Activity context in the OCR engine. */
private object PaddleOcrModelManagerHolder {
    fun create(): PaddleOcrModelManager = throw IllegalStateException(
        "PaddleOcrModelManager phải được khởi tạo bằng Context."
    )
}
