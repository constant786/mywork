package `in`.murad.a4photosheet.portrait

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.tasks.await
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Interface for portrait segmentation to isolate ML Kit behind a small API.
 * Implementations can be swapped for testing or future SDK upgrades.
 */
interface PortraitSegmenter {
    /**
     * Returns a foreground mask as a grayscale Bitmap (same dimensions as input).
     * Alpha = 255 means foreground, 0 means background, intermediate values are soft edges.
     */
    suspend fun segment(bitmap: Bitmap): Bitmap

    fun close()
}

/**
 * ML Kit Selfie Segmentation implementation.
 * Uses SINGLE_IMAGE_MODE as specified for static photos.
 */
class MlKitPortraitSegmenter private constructor(
    private val segmenter: com.google.mlkit.vision.segmentation.Segmenter
) : PortraitSegmenter {

    override suspend fun segment(bitmap: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val mask = segmenter.process(inputImage).await()

        // ML Kit returns a mask at a fixed size (typically 256x256 or similar).
        // We need to scale it to match the input bitmap dimensions.
        val maskWidth = mask.getWidth()
        val maskHeight = mask.getHeight()
        val maskBuffer = mask.getBuffer()

        val outputBitmap = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ALPHA_8)

        // Read mask data - ML Kit selfie segmentation returns float32 confidence values [0,1]
        maskBuffer.rewind()
        val floatBuffer = maskBuffer.asFloatBuffer()
        val maskData = FloatArray(maskWidth * maskHeight)
        floatBuffer.get(maskData)

        // Scale mask to bitmap size using bilinear sampling
        val scaleX = maskWidth.toFloat() / bitmap.width
        val scaleY = maskHeight.toFloat() / bitmap.height

        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                // Sample from mask with bilinear interpolation
                val srcX = x * scaleX
                val srcY = y * scaleY
                val x0 = srcX.toInt().coerceAtMost(maskWidth - 2)
                val y0 = srcY.toInt().coerceAtMost(maskHeight - 2)
                val x1 = x0 + 1
                val y1 = y0 + 1
                val fx = srcX - x0
                val fy = srcY - y0

                val v00 = maskData[y0 * maskWidth + x0]
                val v10 = maskData[y0 * maskWidth + x1]
                val v01 = maskData[y1 * maskWidth + x0]
                val v11 = maskData[y1 * maskWidth + x1]

                val v0 = v00 + (v10 - v00) * fx
                val v1 = v01 + (v11 - v01) * fx
                val confidence = v0 + (v1 - v0) * fy

                val alpha = (confidence * 255).toInt().coerceIn(0, 255)
                outputBitmap.setPixel(x, y, (alpha shl 24) or 0xFFFFFF)
            }
        }

        outputBitmap
    }

    override fun close() {
        segmenter.close()
    }

    companion object {
        @Suppress("UNUSED_PARAMETER")
        fun create(context: Context): MlKitPortraitSegmenter {
            val options = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .build()
            val segmenter = Segmentation.getClient(options)
            return MlKitPortraitSegmenter(segmenter)
        }
    }
}

/**
 * Fake segmenter for testing - returns a deterministic mask fixture.
 */
class FakePortraitSegmenter : PortraitSegmenter {
    override suspend fun segment(bitmap: Bitmap): Bitmap {
        val mask = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ALPHA_8)
        val centerX = bitmap.width / 2
        val centerY = bitmap.height / 2
        val radius = minOf(bitmap.width, bitmap.height) / 3
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val dx = x - centerX
                val dy = y - centerY
                val dist = Math.sqrt((dx * dx + dy * dy).toDouble())
                val alpha: Int
                if (dist < radius - 10) {
                    alpha = 255
                } else if (dist < radius + 10) {
                    alpha = (255 * (1 - (dist - radius + 10) / 20)).toInt()
                } else {
                    alpha = 0
                }
                mask.setPixel(x, y, (alpha shl 24) or 0xFFFFFF)
            }
        }
        return mask
    }

    override fun close() {}
}
