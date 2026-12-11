package `in`.murad.a4photosheet.ui.sheet

import android.content.Intent
import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import `in`.murad.a4photosheet.export.PdfExporter
import `in`.murad.a4photosheet.portrait.PortraitProcessor
import `in`.murad.a4photosheet.presets.LayoutPreset
import `in`.murad.a4photosheet.presets.SheetLayout
import `in`.murad.a4photosheet.sheet.SheetGeometry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State for the sheet preview screen.
 */
sealed interface SheetPreviewState {
    data class Ready(
        val layoutResult: SheetGeometry.LayoutResult,
        val tileBitmap: Bitmap,
        val currentPage: Int = 0
    ) : SheetPreviewState
    data class Exporting(val progress: Float) : SheetPreviewState
    data class ExportSuccess(val pdfUri: Uri, val message: String) : SheetPreviewState
    data class ExportError(val message: String) : SheetPreviewState
}

/**
 * Events from the preview screen.
 */
sealed class SheetPreviewEvent {
    class NavigateBack : SheetPreviewEvent()
    data class ShowToast(val message: String) : SheetPreviewEvent()
}

class SheetPreviewViewModel(
    application: Application,
    private val pdfExporter: PdfExporter,
    private val portraitProcessor: PortraitProcessor
) : AndroidViewModel(application) {

    private val _state = MutableLiveData<SheetPreviewState>()
    val state: LiveData<SheetPreviewState> = _state

    fun consumeEvent() { _event.value = null }

    private val _event = MutableLiveData<SheetPreviewEvent>()
    val event: LiveData<SheetPreviewEvent> = _event

    private var sourceBitmap: Bitmap? = null
    private var sourceMask: Bitmap? = null
    private var backgroundColor: Int = 0

    /**
     * Initializes the preview with the composed tile bitmap and layout.
     */
    fun initialize(
        composedBitmap: Bitmap,
        mask: Bitmap,
        bgColor: Int,
        layout: SheetLayout
    ) {
        // Store references for re-composition if needed
        sourceBitmap = composedBitmap
        sourceMask = mask
        backgroundColor = bgColor

        val layoutResult = SheetGeometry.createLayout(layout)
        _state.value = SheetPreviewState.Ready(layoutResult, composedBitmap)
    }

    /**
     * Changes the current page.
     */
    fun setPage(pageIndex: Int) {
        val currentState = _state.value
        if (currentState is SheetPreviewState.Ready) {
            _state.value = currentState.copy(currentPage = pageIndex)
        }
    }

    /**
     * Exports the sheet to PDF.
     */
    fun exportPdf(fileName: String = "photosheet_${System.currentTimeMillis()}.pdf") {
        val currentState = _state.value
        if (currentState !is SheetPreviewState.Ready) return

        _state.value = SheetPreviewState.Exporting(0f)

        viewModelScope.launch {
            try {
                val pdfUri = pdfExporter.exportToPdf(currentState.layoutResult, currentState.tileBitmap, fileName)
                _state.postValue(SheetPreviewState.ExportSuccess(pdfUri, "PDF saved successfully"))
                _event.postValue(SheetPreviewEvent.ShowToast("PDF saved"))
            } catch (e: Exception) {
                _state.postValue(SheetPreviewState.ExportError("Export failed: ${e.message}"))
                _event.postValue(SheetPreviewEvent.ShowToast("Export failed: ${e.message}"))
            }
        }
    }

    /**
     * Shares the PDF via system share sheet.
     */
    fun sharePdf(pdfUri: Uri) {
        val intent = android.content.Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share PDF")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        getApplication<Application>().startActivity(chooser)
    }

    /**
     * Updates the layout and regenerates the preview.
     */
    fun updateLayout(layout: SheetLayout) {
        val currentState = _state.value
        if (currentState is SheetPreviewState.Ready && sourceBitmap != null && sourceMask != null) {
            val layoutResult = SheetGeometry.createLayout(layout)
            _state.value = currentState.copy(layoutResult = layoutResult)
        }
    }

    /**
     * Changes background color and re-renders the tile.
     */
    fun changeBackgroundColor(newColor: Int) {
        backgroundColor = newColor
        // Re-compose the tile with new background
        val currentState = _state.value
        if (currentState is SheetPreviewState.Ready && sourceBitmap != null && sourceMask != null) {
            val newTile = portraitProcessor.composite(sourceBitmap!!, sourceMask!!, newColor)
            currentState.tileBitmap.recycle()
            _state.value = currentState.copy(tileBitmap = newTile)
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Don't recycle sourceBitmap/sourceMask here - they're owned by EditorViewModel
    }
}
