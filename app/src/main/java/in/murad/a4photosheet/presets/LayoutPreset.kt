package `in`.murad.a4photosheet.presets

import android.os.Parcel
import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Paper orientation.
 */
enum class PaperOrientation {
    PORTRAIT,
    LANDSCAPE
}

/**
 * Saved layout preset (only layout settings, not image-specific).
 */
@Entity(tableName = "layout_presets")
data class LayoutPreset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val photoWidthMm: Double,
    val photoHeightMm: Double,
    val paperOrientation: PaperOrientation = PaperOrientation.PORTRAIT,
    val marginLeftMm: Double = 5.0,
    val marginRightMm: Double = 5.0,
    val marginTopMm: Double = 5.0,
    val marginBottomMm: Double = 5.0,
    val gapHorizontalMm: Double = 2.0,
    val gapVerticalMm: Double = 2.0,
    val showCutMarks: Boolean = false,
    val quantityMode: QuantityMode = QuantityMode.FILL_ONE_SHEET,
    val specificQuantity: Int = 30,
    val createdAt: Long = System.currentTimeMillis()
) {

    enum class QuantityMode {
        FILL_ONE_SHEET,
        SPECIFIC_QUANTITY
    }

    /**
     * Creates a LayoutPreset from the current sheet layout.
     */
    companion object {
        const val STANDARD_PRESET_NAME = "Standard 30-photo sheet"

        fun createStandard(): LayoutPreset = LayoutPreset(
            name = STANDARD_PRESET_NAME,
            photoWidthMm = 35.0,
            photoHeightMm = 45.0,
            paperOrientation = PaperOrientation.PORTRAIT,
            marginLeftMm = 5.0,
            marginRightMm = 5.0,
            marginTopMm = 5.0,
            marginBottomMm = 5.0,
            gapHorizontalMm = 2.0,
            gapVerticalMm = 2.0,
            showCutMarks = false,
            quantityMode = QuantityMode.FILL_ONE_SHEET,
            specificQuantity = 30
        )
    }
}

/**
 * Current sheet layout configuration (mutable for UI).
 */
data class SheetLayout(
    val photoSize: PhotoSize,
    val paperOrientation: PaperOrientation = PaperOrientation.PORTRAIT,
    val marginLeftMm: Double = 5.0,
    val marginRightMm: Double = 5.0,
    val marginTopMm: Double = 5.0,
    val marginBottomMm: Double = 5.0,
    val gapHorizontalMm: Double = 2.0,
    val gapVerticalMm: Double = 2.0,
    val showCutMarks: Boolean = false,
    val quantityMode: LayoutPreset.QuantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET,
    val specificQuantity: Int = 30
) {
    init {
        require(photoSize.validate()) { "Photo dimensions must be positive and finite" }
        require(listOf(marginLeftMm, marginRightMm, marginTopMm, marginBottomMm,
            gapHorizontalMm, gapVerticalMm).all { it.isFinite() && it >= 0 })
        if (quantityMode == LayoutPreset.QuantityMode.SPECIFIC_QUANTITY) {
            require(specificQuantity in 1..`in`.murad.a4photosheet.sheet.SheetGeometry.MAX_COPIES)
        }
    }

    fun toPreset(name: String): LayoutPreset = LayoutPreset(
        name = name,
        photoWidthMm = photoSize.widthMm,
        photoHeightMm = photoSize.heightMm,
        paperOrientation = paperOrientation,
        marginLeftMm = marginLeftMm,
        marginRightMm = marginRightMm,
        marginTopMm = marginTopMm,
        marginBottomMm = marginBottomMm,
        gapHorizontalMm = gapHorizontalMm,
        gapVerticalMm = gapVerticalMm,
        showCutMarks = showCutMarks,
        quantityMode = quantityMode,
        specificQuantity = specificQuantity
    )

    companion object {
        fun fromPreset(preset: LayoutPreset): SheetLayout = SheetLayout(
            photoSize = PhotoSize(preset.photoWidthMm, preset.photoHeightMm, ""),
            paperOrientation = preset.paperOrientation,
            marginLeftMm = preset.marginLeftMm,
            marginRightMm = preset.marginRightMm,
            marginTopMm = preset.marginTopMm,
            marginBottomMm = preset.marginBottomMm,
            gapHorizontalMm = preset.gapHorizontalMm,
            gapVerticalMm = preset.gapVerticalMm,
            showCutMarks = preset.showCutMarks,
            quantityMode = preset.quantityMode,
            specificQuantity = preset.specificQuantity
        )
    }
}
