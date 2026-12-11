package `in`.murad.a4photosheet.export

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import `in`.murad.a4photosheet.sheet.SheetGeometry
import `in`.murad.a4photosheet.sheet.SheetGeometry.LayoutResult
import `in`.murad.a4photosheet.sheet.SheetGeometry.PhotoPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

/**
 * Exports the photo sheet to PDF using Android's PdfDocument.
 * Renders directly from layout and source crop, never from screen capture.
 */
class PdfExporter(private val context: Context) {

    private val contentResolver: ContentResolver = context.contentResolver

    /**
     * Exports the sheet to a PDF file via MediaStore.
     * Returns the content URI of the created PDF.
     */
    suspend fun exportToPdf(
        layoutResult: LayoutResult,
        tileBitmap: Bitmap,
        fileName: String = "photosheet_${System.currentTimeMillis()}.pdf"
    ): Uri = withContext(Dispatchers.IO) {
        val pdfDoc = PdfDocument()

        val pageWidthPoints = SheetGeometry.mmToPoints(layoutResult.paperSize.widthMm).toInt()
        val pageHeightPoints = SheetGeometry.mmToPoints(layoutResult.paperSize.heightMm).toInt()

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPoints, pageHeightPoints, 1).create()

        val positionsByPage = layoutResult.positions.groupBy { it.pageIndex }

        for (pageIndex in 0 until layoutResult.pageCount) {
            val page = pdfDoc.startPage(pageInfo)
            val canvas = page.canvas

            // Fill page background with white
            canvas.drawColor(Color.WHITE)

            val positions = positionsByPage[pageIndex] ?: emptyList()

            // Draw each photo tile
            for (pos in positions) {
                drawPhotoTile(canvas, pos, tileBitmap, layoutResult)
            }

            // Draw cut marks if enabled
            if (layoutResult.margins != null && layoutResult.gaps != null) {
                // Cut marks are drawn in unused space
                drawCutMarks(canvas, layoutResult, pageIndex)
            }

            pdfDoc.finishPage(page)
        }

        // Write to MediaStore
        val uri = writePdfToMediaStore(pdfDoc, fileName)
        pdfDoc.close()
        uri
    }

    /**
     * Draws a single photo tile on the PDF canvas.
     */
    private fun drawPhotoTile(
        canvas: Canvas,
        pos: PhotoPosition,
        tileBitmap: Bitmap,
        layoutResult: LayoutResult
    ) {
        val xPoints = SheetGeometry.mmToPoints(pos.xMm).toFloat()
        val yPoints = SheetGeometry.mmToPoints(pos.yMm).toFloat()
        val widthPoints = SheetGeometry.mmToPoints(pos.widthMm).toFloat()
        val heightPoints = SheetGeometry.mmToPoints(pos.heightMm).toFloat()

        val destRect = android.graphics.RectF(xPoints, yPoints, xPoints + widthPoints, yPoints + heightPoints)

        // Calculate source rect to maintain aspect ratio and fill the frame
        val tileAspect = tileBitmap.width.toFloat() / tileBitmap.height
        val destAspect = widthPoints / heightPoints

        val srcRect = if (tileAspect > destAspect) {
            // Tile is wider - crop horizontally
            val srcHeight = tileBitmap.height.toFloat()
            val srcWidth = srcHeight * destAspect
            val left = (tileBitmap.width - srcWidth) / 2f
            android.graphics.RectF(left, 0f, left + srcWidth, srcHeight)
        } else {
            // Tile is taller - crop vertically
            val srcWidth = tileBitmap.width.toFloat()
            val srcHeight = srcWidth / destAspect
            val top = (tileBitmap.height - srcHeight) / 2f
            android.graphics.RectF(0f, top, srcWidth, top + srcHeight)
        }

        val source = android.graphics.Rect(srcRect.left.toInt(), srcRect.top.toInt(), srcRect.right.toInt(), srcRect.bottom.toInt())
        canvas.drawBitmap(tileBitmap, source, destRect, null)
    }

    /**
     * Draws thin cut marks in the unused margin space.
     */
    private fun drawCutMarks(
        canvas: Canvas,
        layoutResult: LayoutResult,
        pageIndex: Int
    ) {
        val paint = Paint().apply {
            color = Color.BLACK
            strokeWidth = SheetGeometry.mmToPoints(0.2).toFloat() // Thin 0.2mm line
            style = Paint.Style.STROKE
        }

        val paper = layoutResult.paperSize
        val margins = layoutResult.margins
        val capacity = layoutResult.capacity

        val paperWPoints = SheetGeometry.mmToPoints(paper.widthMm).toFloat()
        val paperHPoints = SheetGeometry.mmToPoints(paper.heightMm).toFloat()
        val marginLeftPoints = SheetGeometry.mmToPoints(margins.left).toFloat()
        val marginTopPoints = SheetGeometry.mmToPoints(margins.top).toFloat()

        val photoWPoints = if (capacity.columns > 0) {
            val firstPos = layoutResult.positions.firstOrNull { it.pageIndex == pageIndex && it.column == 0 && it.row == 0 }
            if (firstPos != null) SheetGeometry.mmToPoints(firstPos.widthMm).toFloat() else 0f
        } else 0f

        val photoHPoints = if (capacity.rows > 0) {
            val firstPos = layoutResult.positions.firstOrNull { it.pageIndex == pageIndex && it.column == 0 && it.row == 0 }
            if (firstPos != null) SheetGeometry.mmToPoints(firstPos.heightMm).toFloat() else 0f
        } else 0f

        val gapHPoints = layoutResult.gaps.horizontal * SheetGeometry.POINTS_PER_MM
        val gapVPoints = layoutResult.gaps.vertical * SheetGeometry.POINTS_PER_MM

        // Draw horizontal cut marks (between rows)
        for (row in 0 until capacity.rows - 1) {
            val y = marginTopPoints + (row + 1) * (photoHPoints + gapVPoints.toFloat()) - gapVPoints.toFloat() / 2
            val markLength = SheetGeometry.mmToPoints(3.0).toFloat() // 3mm marks
            
            // Left margin mark
            canvas.drawLine(0f, y, marginLeftPoints - markLength, y, paint)
            canvas.drawLine(marginLeftPoints + markLength, y, marginLeftPoints, y, paint)
            
            // Right margin mark
            val rightStart = marginLeftPoints + capacity.columns * (photoHPoints + gapHPoints.toFloat()) - gapHPoints.toFloat()
            canvas.drawLine(rightStart, y, rightStart + markLength, y, paint)
            canvas.drawLine(paperWPoints - markLength, y, paperWPoints, y, paint)
        }

        // Draw vertical cut marks (between columns)
        for (col in 0 until capacity.columns - 1) {
            val x = marginLeftPoints + (col + 1) * (photoWPoints + gapHPoints.toFloat()) - gapHPoints.toFloat() / 2
            val markLength = SheetGeometry.mmToPoints(3.0).toFloat()
            
            // Top margin mark
            canvas.drawLine(x, 0f, x, marginTopPoints - markLength, paint)
            canvas.drawLine(x, marginTopPoints + markLength, x, marginTopPoints, paint)
            
            // Bottom margin mark
            val bottomStart = marginTopPoints + capacity.rows * (photoHPoints + gapVPoints.toFloat()) - gapVPoints.toFloat()
            canvas.drawLine(x, bottomStart, x, bottomStart + markLength, paint)
            canvas.drawLine(x, paperHPoints - markLength, x, paperHPoints, paint)
        }
    }

    /**
     * Writes the PDF document to MediaStore and returns the content URI.
     */
    private fun writePdfToMediaStore(pdfDoc: PdfDocument, fileName: String): Uri {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Documents/A4PhotoSheet")
            }
        }

        val uri = contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
            ?: throw IOException("Failed to create MediaStore entry")

        val outputStream: OutputStream = contentResolver.openOutputStream(uri)
            ?: throw IOException("Failed to open output stream for $uri")

        try {
            pdfDoc.writeTo(outputStream)
            outputStream.flush()
        } finally {
            outputStream.close()
        }

        return uri
    }

    /**
     * Creates a shareable read-only content URI for an existing PDF.
     */
    fun createShareableUri(pdfUri: Uri): Uri {
        // The MediaStore URI is already shareable with FLAG_GRANT_READ_URI_PERMISSION
        return pdfUri
    }
}
