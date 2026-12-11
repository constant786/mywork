package `in`.murad.a4photosheet.presets

import android.graphics.Color

/**
 * Represents a background color for the photo sheet.
 */
data class BackgroundColor(
    val color: Int,
    val label: String,
    val id: String
) {
    companion object {
        // Built-in background colours - single source of truth
        val LIGHT_BLUE = BackgroundColor(0xFFBFDFFF.toInt(), "Light blue", "light_blue")
        val WHITE = BackgroundColor(0xFFFFFFFF.toInt(), "White", "white")
        val LIGHT_GREY = BackgroundColor(0xFFE6E6E6.toInt(), "Light grey", "light_grey")

        val BUILT_IN_COLORS = listOf(LIGHT_BLUE, WHITE, LIGHT_GREY)
        val DEFAULT = LIGHT_BLUE

        fun findById(id: String): BackgroundColor? = BUILT_IN_COLORS.find { it.id == id }
    }
}
