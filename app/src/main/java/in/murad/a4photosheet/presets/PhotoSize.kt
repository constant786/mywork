package `in`.murad.a4photosheet.presets

/**
 * Represents a photo size in millimetres.
 * All dimensions are stored as Double for precision.
 */
data class PhotoSize(
    val widthMm: Double,
    val heightMm: Double,
    val label: String
) {
    companion object {
        // Built-in presets
        val SIZE_35x45 = PhotoSize(35.0, 45.0, "35 × 45 mm")
        val SIZE_25x35 = PhotoSize(25.0, 35.0, "25 × 35 mm")
        val SIZE_2x2_IN = PhotoSize(50.8, 50.8, "2 × 2 in (50.8 × 50.8 mm)")

        val BUILT_IN_PRESETS = listOf(SIZE_35x45, SIZE_25x35, SIZE_2x2_IN)

        fun findByDimensions(widthMm: Double, heightMm: Double, tolerance: Double = 0.01): PhotoSize? {
            return BUILT_IN_PRESETS.find { 
                Math.abs(it.widthMm - widthMm) < tolerance && Math.abs(it.heightMm - heightMm) < tolerance 
            }
        }
    }

    /**
     * Returns a new PhotoSize with width and height swapped.
     */
    fun swapped(): PhotoSize = PhotoSize(heightMm, widthMm, "$heightMm × $widthMm mm")

    /**
     * Aspect ratio (width / height).
     */
    val aspectRatio: Double
        get() = widthMm / heightMm

    /**
     * Validates that dimensions are positive and finite.
     */
    fun validate(): Boolean {
        return widthMm > 0 && heightMm > 0 &&
               widthMm.isFinite() && heightMm.isFinite() &&
               widthMm <= 500 && heightMm <= 500 // Reasonable upper bound
    }
}
