package `in`.murad.a4photosheet.portrait

import kotlin.math.roundToInt
import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Result of decoding and orienting an image from a content URI.
 */
data class DecodedImage(
    val bitmap: Bitmap,
    val originalWidth: Int,
    val originalHeight: Int,
    val exifOrientation: Int = ExifInterface.ORIENTATION_NORMAL
) : Closeable {
    override fun close() {
        bitmap.recycle()
    }
}

/**
 * Processes portrait images: decode, orient, segment, composite, and refine.
 */
class PortraitProcessor(
    private val context: Context,
    private val segmenter: PortraitSegmenter
) {

    private val contentResolver: ContentResolver = context.contentResolver
    private val tempDir: File = File(context.cacheDir, "temp_images").apply { mkdirs() }

    /**
     * Maximum dimension for preview (downsampled).
     */
    companion object {
        const val MAX_PREVIEW_DIMENSION = 2048
        const val MAX_WORKING_DIMENSION = 4096
    }

    /**
     * Decode image from URI, apply EXIF orientation, and downsample for preview.
     */
    suspend fun decodeAndOrient(uri: Uri): DecodedImage = withContext(Dispatchers.IO) {
        val inputStream: InputStream = contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open input stream for $uri")

        // First pass: read EXIF orientation and dimensions
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeStream(inputStream, null, options)
        inputStream.close()

        val originalWidth = options.outWidth
        val originalHeight = options.outHeight

        val exifOrientation = readExifOrientation(uri)

        // Calculate downsample factor for preview
        val scaleFactor = calculateDownsampleFactor(originalWidth, originalHeight, MAX_PREVIEW_DIMENSION)

        // Second pass: decode with downsampling
        val decodeStream = contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open input stream for $uri (second pass)")

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = scaleFactor
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var bitmap = BitmapFactory.decodeStream(decodeStream, null, decodeOptions)
            ?: throw IOException("Failed to decode bitmap from $uri")
        decodeStream.close()

        // Apply EXIF orientation
        bitmap = applyExifOrientation(bitmap, exifOrientation)

        // Ensure bitmap is mutable
        if (!bitmap.isMutable) {
            val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
            bitmap.recycle()
            bitmap = mutableBitmap
        }

        DecodedImage(bitmap, originalWidth, originalHeight, exifOrientation)
    }

    /**
     * Reads EXIF orientation from the image file.
     */
    private fun readExifOrientation(uri: Uri): Int {
        return try {
            val pfd = contentResolver.openFileDescriptor(uri, "r")
            if (pfd == null) return ExifInterface.ORIENTATION_NORMAL
            val exif = ExifInterface(pfd.fileDescriptor)
            pfd.close()
            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    /**
     * Calculates the downsample factor (powers of 2) to fit within maxDimension.
     */
    private fun calculateDownsampleFactor(width: Int, height: Int, maxDimension: Int): Int {
        var factor = 1
        while (width / factor > maxDimension || height / factor > maxDimension) {
            factor *= 2
        }
        return factor
    }

    /**
     * Applies EXIF orientation to a bitmap.
     */
    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        return when (orientation) {
            ExifInterface.ORIENTATION_NORMAL -> bitmap
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> flipBitmap(bitmap, true, false)
            ExifInterface.ORIENTATION_ROTATE_180 -> rotateBitmap(bitmap, 180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> flipBitmap(bitmap, false, true)
            ExifInterface.ORIENTATION_TRANSPOSE -> transposeBitmap(bitmap, true)
            ExifInterface.ORIENTATION_ROTATE_90 -> rotateBitmap(bitmap, 90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> transposeBitmap(bitmap, false)
            ExifInterface.ORIENTATION_ROTATE_270 -> rotateBitmap(bitmap, 270f)
            else -> bitmap
        }
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private fun flipBitmap(bitmap: Bitmap, horizontal: Boolean, vertical: Boolean): Bitmap {
        val matrix = Matrix().apply {
            if (horizontal) postScale(-1f, 1f)
            if (vertical) postScale(1f, -1f)
            postTranslate(
                if (horizontal) bitmap.width.toFloat() else 0f,
                if (vertical) bitmap.height.toFloat() else 0f
            )
        }
        val flipped = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (flipped != bitmap) bitmap.recycle()
        return flipped
    }

    private fun transposeBitmap(bitmap: Bitmap, transpose: Boolean): Bitmap {
        val matrix = Matrix().apply {
            if (transpose) {
                postRotate(90f)
                postScale(1f, -1f)
                postTranslate(0f, bitmap.width.toFloat())
            } else {
                postRotate(270f)
                postScale(-1f, 1f)
                postTranslate(bitmap.height.toFloat(), 0f)
            }
        }
        val transposed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transposed != bitmap) bitmap.recycle()
        return transposed
    }

    /**
     * Creates a working bitmap for segmentation (bounded by MAX_WORKING_DIMENSION).
     * Returns the working bitmap and the scale factor to map back to source coordinates.
     */
    fun createWorkingBitmap(source: Bitmap): Pair<Bitmap, Float> {
        val scale = minOf(
            1f,
            MAX_WORKING_DIMENSION.toFloat() / source.width,
            MAX_WORKING_DIMENSION.toFloat() / source.height
        )
        if (scale >= 1f) return source to 1f

        val workingWidth = (source.width * scale).roundToInt()
        val workingHeight = (source.height * scale).roundToInt()
        val working = Bitmap.createScaledBitmap(source, workingWidth, workingHeight, true)
        return working to scale
    }

    /**
     * Upscales a mask from working coordinates to source coordinates.
     */
    fun upscaleMask(mask: Bitmap, scale: Float): Bitmap {
        if (scale >= 1f) return mask
        val upscaled = Bitmap.createScaledBitmap(mask, mask.width, mask.height, true)
        return upscaled
    }

    /**
     * Composites the foreground over a solid background color using the alpha mask.
     */
    fun composite(foreground: Bitmap, mask: Bitmap, backgroundColor: Int): Bitmap {
        val result = Bitmap.createBitmap(foreground.width, foreground.height, Bitmap.Config.ARGB_8888)
        val fgPixels = IntArray(foreground.width * foreground.height)
        val maskPixels = IntArray(mask.width * mask.height)
        val outPixels = IntArray(result.width * result.height)

        foreground.getPixels(fgPixels, 0, foreground.width, 0, 0, foreground.width, foreground.height)
        mask.getPixels(maskPixels, 0, mask.width, 0, 0, mask.width, mask.height)

        val bgR = (backgroundColor shr 16) and 0xFF
        val bgG = (backgroundColor shr 8) and 0xFF
        val bgB = backgroundColor and 0xFF

        for (i in fgPixels.indices) {
            val fg = fgPixels[i]
            val alpha = (maskPixels[i] shr 24) and 0xFF
            if (alpha == 255) {
                outPixels[i] = fg
            } else if (alpha == 0) {
                outPixels[i] = 0xFF000000.toInt() or (bgR shl 16) or (bgG shl 8) or bgB
            } else {
                val fgR = (fg shr 16) and 0xFF
                val fgG = (fg shr 8) and 0xFF
                val fgB = fg and 0xFF
                val invAlpha = 255 - alpha
                val r = (fgR * alpha + bgR * invAlpha) / 255
                val g = (fgG * alpha + bgG * invAlpha) / 255
                val b = (fgB * alpha + bgB * invAlpha) / 255
                outPixels[i] = 0xFF000000.toInt() or (r shl 16) or (g shl 8) or b
            }
        }

        result.setPixels(outPixels, 0, result.width, 0, 0, result.width, result.height)
        return result
    }

    /**
     * Saves a bitmap to a temporary file and returns the URI.
     */
    suspend fun saveTempBitmap(bitmap: Bitmap, prefix: String): Uri = withContext(Dispatchers.IO) {
        val file = File(tempDir, "${prefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        Uri.fromFile(file)
    }

    /**
     * Cleans up temporary files.
     */
    fun cleanupTempFiles() {
        tempDir.listFiles()?.forEach { it.delete() }
    }
}
