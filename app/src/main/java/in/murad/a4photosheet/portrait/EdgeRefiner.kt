package `in`.murad.a4photosheet.portrait

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import java.util.ArrayDeque

/**
 * Represents a brush stroke for mask refinement.
 */
data class BrushStroke(
    val points: List<PointF>,
    val radius: Float,
    val mode: Mode
) {
    enum class Mode {
        ERASE,   // Set alpha to 0 (background)
        RESTORE  // Set alpha to 255 (foreground)
    }
}

/**
 * Manages mask refinement with undo/redo support.
 * Stores corrections in image coordinates.
 */
class EdgeRefiner {
    private val strokes = ArrayDeque<BrushStroke>()
    private val undoneStrokes = ArrayDeque<BrushStroke>()
    private var baseMask: Bitmap? = null

    fun setBaseMask(mask: Bitmap) {
        baseMask?.recycle()
        baseMask = mask.copy(Bitmap.Config.ALPHA_8, true)
        strokes.clear()
        undoneStrokes.clear()
    }

    fun addStroke(stroke: BrushStroke) {
        strokes.addLast(stroke)
        undoneStrokes.clear()
    }

    fun undo(): Boolean {
        val last = strokes.pollLast()
        if (last != null) {
            undoneStrokes.addLast(last)
            return true
        }
        return false
    }

    fun redo(): Boolean {
        val last = undoneStrokes.pollLast()
        if (last != null) {
            strokes.addLast(last)
            return true
        }
        return false
    }

    fun canUndo(): Boolean = strokes.isNotEmpty()
    fun canRedo(): Boolean = undoneStrokes.isNotEmpty()

    fun reset() {
        strokes.clear()
        undoneStrokes.clear()
    }

    /**
     * Applies all strokes to the base mask and returns the refined mask.
     * Caller is responsible for recycling the returned bitmap.
     */
    fun apply(): Bitmap? {
        val base = baseMask ?: return null
        val refined = base.copy(Bitmap.Config.ALPHA_8, true)
        val canvas = Canvas(refined)

        val erasePaint = Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            isAntiAlias = true
        }

        val restorePaint = Paint().apply {
            color = 0xFFFFFFFF.toInt()
            isAntiAlias = true
        }

        for (stroke in strokes) {
            val paint = if (stroke.mode == BrushStroke.Mode.ERASE) erasePaint else restorePaint
            val path = Path()
            val points = stroke.points
            if (points.isNotEmpty()) {
                path.moveTo(points[0].x, points[0].y)
                for (i in 1 until points.size) {
                    val p = points[i]
                    path.lineTo(p.x, p.y)
                }
                // Draw thick line by drawing circles along the path
                val radius = stroke.radius
                for (p in points) {
                    canvas.drawCircle(p.x, p.y, radius, paint)
                }
            }
        }

        return refined
    }

    fun getBaseMask(): Bitmap? = baseMask

    fun close() {
        baseMask?.recycle()
        baseMask = null
    }
}
