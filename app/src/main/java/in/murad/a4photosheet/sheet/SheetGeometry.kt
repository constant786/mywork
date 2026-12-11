package `in`.murad.a4photosheet.sheet

import `in`.murad.a4photosheet.presets.LayoutPreset
import `in`.murad.a4photosheet.presets.PhotoSize
import `in`.murad.a4photosheet.presets.PaperOrientation
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin geometry engine for sheet layout and pagination.
 * All calculations in millimetres using double precision.
 */
object SheetGeometry {

    // A4 dimensions in mm
    const val A4_WIDTH_MM = 210.0
    const val A4_HEIGHT_MM = 297.0

    // PDF points per mm
    const val POINTS_PER_MM = 72.0 / 25.4

    // Maximum number of copies to prevent runaway layouts
    const val MAX_COPIES = 1000

    // Tiny tolerance for floating-point equality
    private const val EPSILON = 1e-9

    /**
     * Paper size for the current orientation.
     */
    data class PaperSize(val widthMm: Double, val heightMm: Double)

    fun getPaperSize(orientation: PaperOrientation): PaperSize = when (orientation) {
        PaperOrientation.PORTRAIT -> PaperSize(A4_WIDTH_MM, A4_HEIGHT_MM)
        PaperOrientation.LANDSCAPE -> PaperSize(A4_HEIGHT_MM, A4_WIDTH_MM)
    }

    /**
     * Calculates how many photos fit on one page.
     * Uses floor((usableLength + gap) / (photoLength + gap)) for each axis.
     */
    data class PageCapacity(
        val columns: Int,
        val rows: Int,
        val photosPerPage: Int,
        val usableWidthMm: Double,
        val usableHeightMm: Double
    )

    fun calculatePageCapacity(
        photoSize: PhotoSize,
        paperOrientation: PaperOrientation,
        margins: Margins,
        gaps: Gaps
    ): PageCapacity {
        val paper = getPaperSize(paperOrientation)
        val usableWidth = paper.widthMm - margins.left - margins.right
        val usableHeight = paper.heightMm - margins.top - margins.bottom

        if (usableWidth <= 0 || usableHeight <= 0) {
            return PageCapacity(0, 0, 0, usableWidth, usableHeight)
        }

        val (photoW, photoH) = when (paperOrientation) {
            PaperOrientation.PORTRAIT -> photoSize.widthMm to photoSize.heightMm
            PaperOrientation.LANDSCAPE -> photoSize.heightMm to photoSize.widthMm
        }

        // Check if photo fits at all
        if (photoW > usableWidth + EPSILON || photoH > usableHeight + EPSILON) {
            return PageCapacity(0, 0, 0, usableWidth, usableHeight)
        }

        // Calculate columns and rows using the formula:
        // floor((usableLength + gap) / (photoLength + gap))
        val columns = floor((usableWidth + gaps.horizontal + EPSILON) / (photoW + gaps.horizontal)).toInt()
        val rows = floor((usableHeight + gaps.vertical + EPSILON) / (photoH + gaps.vertical)).toInt()

        val clampedColumns = max(0, columns)
        val clampedRows = max(0, rows)

        return PageCapacity(
            columns = clampedColumns,
            rows = clampedRows,
            photosPerPage = clampedColumns * clampedRows,
            usableWidthMm = usableWidth,
            usableHeightMm = usableHeight
        )
    }

    /**
     * Calculates total pages needed for a given quantity.
     */
    fun calculatePageCount(capacity: PageCapacity, quantity: Int): Int {
        if (capacity.photosPerPage <= 0) return 0
        return ((quantity + capacity.photosPerPage - 1) / capacity.photosPerPage).coerceAtLeast(1)
    }

    /**
     * Calculates the position (top-left) of each photo on a page.
     * Origin is top-left inside the margins.
     */
    data class PhotoPosition(
        val pageIndex: Int,
        val column: Int,
        val row: Int,
        val xMm: Double,
        val yMm: Double,
        val widthMm: Double,
        val heightMm: Double
    )

    fun generatePositions(
        photoSize: PhotoSize,
        paperOrientation: PaperOrientation,
        margins: Margins,
        gaps: Gaps,
        capacity: PageCapacity,
        pageCount: Int
    ): List<PhotoPosition> {
        val positions = mutableListOf<PhotoPosition>()
        val paper = getPaperSize(paperOrientation)

        val (photoW, photoH) = when (paperOrientation) {
            PaperOrientation.PORTRAIT -> photoSize.widthMm to photoSize.heightMm
            PaperOrientation.LANDSCAPE -> photoSize.heightMm to photoSize.widthMm
        }

        for (page in 0 until pageCount) {
            for (row in 0 until capacity.rows) {
                for (col in 0 until capacity.columns) {
                    val x = margins.left + col * (photoW + gaps.horizontal)
                    val y = margins.top + row * (photoH + gaps.vertical)

                    positions.add(PhotoPosition(
                        pageIndex = page,
                        column = col,
                        row = row,
                        xMm = x,
                        yMm = y,
                        widthMm = photoW,
                        heightMm = photoH
                    ))
                }
            }
        }
        return positions
    }

    /**
     * Converts mm to PDF points (1 point = 1/72 inch).
     * Preserves fractional coordinates.
     */
    fun mmToPoints(mm: Double): Double = mm * POINTS_PER_MM

    /**
     * Validates layout parameters.
     * Throws IllegalArgumentException for invalid values.
     */
    fun validateLayout(
        photoSize: PhotoSize,
        margins: Margins,
        gaps: Gaps,
        quantity: Int
    ) {
        if (!photoSize.validate()) {
            throw IllegalArgumentException("Photo size must be positive, finite, and reasonable")
        }
        if (margins.left < 0 || margins.right < 0 || margins.top < 0 || margins.bottom < 0) {
            throw IllegalArgumentException("Margins cannot be negative")
        }
        if (gaps.horizontal < 0 || gaps.vertical < 0) {
            throw IllegalArgumentException("Gaps cannot be negative")
        }
        if (!margins.left.isFinite() || !margins.right.isFinite() ||
            !margins.top.isFinite() || !margins.bottom.isFinite() ||
            !gaps.horizontal.isFinite() || !gaps.vertical.isFinite()) {
            throw IllegalArgumentException("Margins and gaps must be finite")
        }
        if (quantity <= 0) {
            throw IllegalArgumentException("Quantity must be positive")
        }
        if (quantity > MAX_COPIES) {
            throw IllegalArgumentException("Quantity exceeds maximum of $MAX_COPIES")
        }
    }

    data class Margins(
        val left: Double,
        val right: Double,
        val top: Double,
        val bottom: Double
    )

    data class Gaps(
        val horizontal: Double,
        val vertical: Double
    )

    /**
     * Creates layout from SheetLayout config.
     */
    fun createLayout(layout: `in`.murad.a4photosheet.presets.SheetLayout): LayoutResult {
        val margins = Margins(
            layout.marginLeftMm, layout.marginRightMm,
            layout.marginTopMm, layout.marginBottomMm
        )
        val gaps = Gaps(layout.gapHorizontalMm, layout.gapVerticalMm)

        validateLayout(layout.photoSize, margins, gaps, 
            if (layout.quantityMode == LayoutPreset.QuantityMode.FILL_ONE_SHEET) 
                MAX_COPIES else layout.specificQuantity)

        val capacity = calculatePageCapacity(
            layout.photoSize, layout.paperOrientation, margins, gaps
        )

        val quantity = if (layout.quantityMode == LayoutPreset.QuantityMode.FILL_ONE_SHEET) {
            capacity.photosPerPage
        } else {
            layout.specificQuantity
        }

        val pageCount = calculatePageCount(capacity, quantity)
        val positions = generatePositions(
            layout.photoSize, layout.paperOrientation, margins, gaps, capacity, pageCount
        )

        return LayoutResult(
            capacity = capacity,
            pageCount = pageCount,
            totalPhotos = quantity,
            positions = positions.take(quantity),
            paperSize = getPaperSize(layout.paperOrientation),
            margins = margins,
            gaps = gaps
        )
    }

    data class LayoutResult(
        val capacity: PageCapacity,
        val pageCount: Int,
        val totalPhotos: Int,
        val positions: List<PhotoPosition>,
        val paperSize: PaperSize,
        val margins: Margins,
        val gaps: Gaps
    )
}
