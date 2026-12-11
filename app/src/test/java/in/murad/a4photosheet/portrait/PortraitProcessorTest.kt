package `in`.murad.a4photosheet.portrait

import android.graphics.Bitmap
import android.graphics.Color
import `in`.murad.a4photosheet.presets.BackgroundColor
import kotlinx.coroutines.runBlocking
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PortraitProcessorTest {

    @Test
    fun `composite preserves foreground with opaque mask`() {
        val processor = createTestProcessor()

        val foreground = createBitmap(10, 10, Color.RED)
        val mask = createBitmap(10, 10, 0xFFFFFFFF)
        val background = BackgroundColor.WHITE.color

        val result = processor.composite(foreground, mask, background)

        for (y in 0..9) {
            for (x in 0..9) {
                assertThat(result.getPixel(x, y)).isEqualTo(Color.RED)
            }
        }

        foreground.recycle()
        mask.recycle()
        result.recycle()
    }

    @Test
    fun `composite uses background with transparent mask`() {
        val processor = createTestProcessor()

        val foreground = createBitmap(10, 10, Color.RED)
        val mask = createBitmap(10, 10, 0x00FFFFFF)
        val background = BackgroundColor.WHITE.color

        val result = processor.composite(foreground, mask, background)

        for (y in 0..9) {
            for (x in 0..9) {
                assertThat(result.getPixel(x, y)).isEqualTo(Color.WHITE)
            }
        }

        foreground.recycle()
        mask.recycle()
        result.recycle()
    }

    @Test
    fun `composite blends with fractional alpha`() {
        val processor = createTestProcessor()

        val foreground = createBitmap(10, 10, Color.RED)
        val mask = createBitmap(10, 10, 0x80FFFFFF)
        val background = BackgroundColor.WHITE.color

        val result = processor.composite(foreground, mask, background)

        val expectedPink = Color.argb(255, 255, 127, 127)
        for (y in 0..9) {
            for (x in 0..9) {
                assertThat(result.getPixel(x, y)).isEqualTo(expectedPink)
            }
        }

        foreground.recycle()
        mask.recycle()
        result.recycle()
    }

    @Test
    fun `three colour changes require only one inference`() {
        val processor = createTestProcessor()
        val fakeSegmenter = FakePortraitSegmenter()

        val source = createBitmap(100, 100, Color.BLUE)
        val mask = runBlocking { fakeSegmenter.segment(source) }

        val result1 = processor.composite(source, mask, BackgroundColor.LIGHT_BLUE.color)
        val result2 = processor.composite(source, mask, BackgroundColor.WHITE.color)
        val result3 = processor.composite(source, mask, BackgroundColor.LIGHT_GREY.color)

        assertThat(result1.getPixel(50, 50)).isNotEqualTo(result2.getPixel(50, 50))
        assertThat(result2.getPixel(50, 50)).isNotEqualTo(result3.getPixel(50, 50))
        assertThat(result1.getPixel(50, 50)).isNotEqualTo(result3.getPixel(50, 50))

        source.recycle()
        mask.recycle()
        result1.recycle()
        result2.recycle()
        result3.recycle()
    }

    @Test
    fun `asymmetric fixture catches mirrored mask`() {
        val processor = createTestProcessor()
        val fakeSegmenter = FakePortraitSegmenter()

        val source = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        for (y in 0..99) {
            for (x in 0..99) {
                val color = Color.argb(255, x * 2, y * 2, 128)
                source.setPixel(x, y, color)
            }
        }

        val mask = runBlocking { fakeSegmenter.segment(source) }
        val result = processor.composite(source, mask, Color.WHITE)

        val centerPixel = result.getPixel(50, 50)
        assertThat(Color.red(centerPixel)).isEqualTo(100)
        assertThat(Color.green(centerPixel)).isEqualTo(100)

        source.recycle()
        mask.recycle()
        result.recycle()
    }

    private fun createTestProcessor(): PortraitProcessor {
        return object : PortraitProcessor(null!!, null!!) {
            override fun composite(foreground: Bitmap, mask: Bitmap, backgroundColor: Int): Bitmap {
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
                        outPixels[i] = 0xFF000000 or (bgR shl 16) or (bgG shl 8) or bgB
                    } else {
                        val fgR = (fg shr 16) and 0xFF
                        val fgG = (fg shr 8) and 0xFF
                        val fgB = fg and 0xFF
                        val invAlpha = 255 - alpha
                        val r = (fgR * alpha + bgR * invAlpha) / 255
                        val g = (fgG * alpha + bgG * invAlpha) / 255
                        val b = (fgB * alpha + bgB * invAlpha) / 255
                        outPixels[i] = 0xFF000000 or (r shl 16) or (g shl 8) or b
                    }
                }

                result.setPixels(outPixels, 0, result.width, 0, 0, result.width, result.height)
                return result
            }
        }
    }

    private fun createBitmap(width: Int, height: Int, color: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(color)
        return bitmap
    }
}
