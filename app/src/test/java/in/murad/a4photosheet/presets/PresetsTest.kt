package `in`.murad.a4photosheet.presets

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class PresetsTest {

    @Test
    fun `built-in photo sizes are correct`() {
        assertThat(PhotoSize.SIZE_35x45.widthMm).isEqualTo(35.0)
        assertThat(PhotoSize.SIZE_35x45.heightMm).isEqualTo(45.0)
        assertThat(PhotoSize.SIZE_35x45.label).isEqualTo("35 × 45 mm")

        assertThat(PhotoSize.SIZE_25x35.widthMm).isEqualTo(25.0)
        assertThat(PhotoSize.SIZE_25x35.heightMm).isEqualTo(35.0)

        assertThat(PhotoSize.SIZE_2x2_IN.widthMm).isEqualTo(50.8)
        assertThat(PhotoSize.SIZE_2x2_IN.heightMm).isEqualTo(50.8)
    }

    @Test
    fun `swapped photo size reverses dimensions`() {
        val swapped = PhotoSize.SIZE_35x45.swapped()
        assertThat(swapped.widthMm).isEqualTo(45.0)
        assertThat(swapped.heightMm).isEqualTo(35.0)
    }

    @Test
    fun `photo size validation rejects invalid`() {
        assertThat(PhotoSize(0.0, 45.0, "").validate()).isFalse()
        assertThat(PhotoSize(-1.0, 45.0, "").validate()).isFalse()
        assertThat(PhotoSize(Double.NaN, 45.0, "").validate()).isFalse()
        assertThat(PhotoSize(35.0, 45.0, "").validate()).isTrue()
    }

    @Test
    fun `background colors are correct`() {
        assertThat(BackgroundColor.LIGHT_BLUE.color).isEqualTo(0xFFBFDFFF.toInt())
        assertThat(BackgroundColor.LIGHT_BLUE.label).isEqualTo("Light blue")
        assertThat(BackgroundColor.LIGHT_BLUE.id).isEqualTo("light_blue")

        assertThat(BackgroundColor.WHITE.color).isEqualTo(0xFFFFFFFF.toInt())
        assertThat(BackgroundColor.LIGHT_GREY.color).isEqualTo(0xFFE6E6E6.toInt())
    }

    @Test
    fun `standard layout preset has correct defaults`() {
        val preset = LayoutPreset.createStandard()

        assertThat(preset.name).isEqualTo("Standard 30-photo sheet")
        assertThat(preset.photoWidthMm).isEqualTo(35.0)
        assertThat(preset.photoHeightMm).isEqualTo(45.0)
        assertThat(preset.paperOrientation).isEqualTo(`in`.murad.a4photosheet.presets.PaperOrientation.PORTRAIT)
        assertThat(preset.marginLeftMm).isEqualTo(5.0)
        assertThat(preset.marginRightMm).isEqualTo(5.0)
        assertThat(preset.marginTopMm).isEqualTo(5.0)
        assertThat(preset.marginBottomMm).isEqualTo(5.0)
        assertThat(preset.gapHorizontalMm).isEqualTo(2.0)
        assertThat(preset.gapVerticalMm).isEqualTo(2.0)
        assertThat(preset.showCutMarks).isFalse()
        assertThat(preset.quantityMode).isEqualTo(LayoutPreset.QuantityMode.FILL_ONE_SHEET)
        assertThat(preset.specificQuantity).isEqualTo(30)
    }

    @Test
    fun `sheet layout converts to and from preset`() {
        val layout = SheetLayout(
            photoSize = PhotoSize.SIZE_25x35,
            paperOrientation = `in`.murad.a4photosheet.presets.PaperOrientation.LANDSCAPE,
            marginLeftMm = 10.0,
            quantityMode = LayoutPreset.QuantityMode.SPECIFIC_QUANTITY,
            specificQuantity = 50
        )

        val preset = layout.toPreset("Test Preset")
        assertThat(preset.photoWidthMm).isEqualTo(25.0)
        assertThat(preset.photoHeightMm).isEqualTo(35.0)
        assertThat(preset.paperOrientation).isEqualTo(`in`.murad.a4photosheet.presets.PaperOrientation.LANDSCAPE)
        assertThat(preset.marginLeftMm).isEqualTo(10.0)
        assertThat(preset.quantityMode).isEqualTo(LayoutPreset.QuantityMode.SPECIFIC_QUANTITY)
        assertThat(preset.specificQuantity).isEqualTo(50)

        val restored = SheetLayout.fromPreset(preset)
        assertThat(restored.photoSize.widthMm).isEqualTo(25.0)
        assertThat(restored.paperOrientation).isEqualTo(`in`.murad.a4photosheet.presets.PaperOrientation.LANDSCAPE)
        assertThat(restored.marginLeftMm).isEqualTo(10.0)
        assertThat(restored.quantityMode).isEqualTo(LayoutPreset.QuantityMode.SPECIFIC_QUANTITY)
        assertThat(restored.specificQuantity).isEqualTo(50)
    }
}
