package `in`.murad.a4photosheet.ui.editor

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import `in`.murad.a4photosheet.portrait.DecodedImage
import `in`.murad.a4photosheet.portrait.EdgeRefiner
import `in`.murad.a4photosheet.portrait.PortraitProcessor
import `in`.murad.a4photosheet.portrait.PortraitSegmenter
import `in`.murad.a4photosheet.presets.BackgroundColor
import `in`.murad.a4photosheet.presets.LayoutPreset
import `in`.murad.a4photosheet.presets.PhotoSize
import `in`.murad.a4photosheet.presets.SheetLayout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State for the editor screen.
 */
sealed interface EditorState {
    data class Idle(val message: String = "") : EditorState
    data class Loading(val progress: Float = 0f) : EditorState
    data class Ready(
        val sourceImage: DecodedImage,
        val workingImage: Bitmap,
        val mask: Bitmap,
        val composite: Bitmap,
        val backgroundColor: BackgroundColor,
        val layout: SheetLayout,
        val edgeRefiner: EdgeRefiner
    ) : EditorState
    data class Error(val message: String, val recoverable: Boolean) : EditorState
}

/**
 * Events from the editor that need one-time handling.
 */
sealed class EditorEvent {
    data class NavigateToPreview(val layout: SheetLayout) : EditorEvent()
    data class ShowError(val message: String) : EditorEvent()
    data class SegmentationFailed(val sourceUri: Uri) : EditorEvent()
}

class EditorViewModel(
    application: Application,
    private val portraitProcessor: PortraitProcessor,
    private val segmenter: PortraitSegmenter
) : AndroidViewModel(application) {

    private val _state = MutableLiveData<EditorState>()
    val state: LiveData<EditorState> = _state

    fun consumeEvent() { _event.value = null }

    private val _event = MutableLiveData<EditorEvent>()
    val event: LiveData<EditorEvent> = _event

    private var segmentationJob: Job? = null
    private var currentSourceUri: Uri? = null
    private var currentSourceBitmap: Bitmap? = null
    private var currentWorkingBitmap: Bitmap? = null
    private var currentMask: Bitmap? = null

    init {
        _state.value = EditorState.Idle("Tap \"Choose photo\" to start")
    }

    /**
     * Starts a new job with the given image URI.
     */
    fun startNewJob(uri: Uri) {
        // Cancel any ongoing segmentation
        segmentationJob?.cancel()
        cleanupBitmaps()

        currentSourceUri = uri
        _state.value = EditorState.Loading(0f)

        segmentationJob = viewModelScope.launch {
            try {
                val decoded = portraitProcessor.decodeAndOrient(uri)
                currentSourceBitmap = decoded.bitmap

                // Create working bitmap for segmentation
                val (workingBitmap, scale) = portraitProcessor.createWorkingBitmap(decoded.bitmap)
                currentWorkingBitmap = workingBitmap

                // Segment
                _state.postValue(EditorState.Loading(0.5f))
                val mask = segmenter.segment(workingBitmap)
                currentMask = mask

                // Default background color
                val bgColor = BackgroundColor.DEFAULT

                // Composite
                val composite = portraitProcessor.composite(decoded.bitmap, mask, bgColor.color)

                // Create edge refiner
                val edgeRefiner = EdgeRefiner().apply { setBaseMask(mask) }

                // Default layout
                val layout = SheetLayout(
                    photoSize = PhotoSize.SIZE_35x45,
                    paperOrientation = `in`.murad.a4photosheet.presets.PaperOrientation.PORTRAIT
                )

                _state.postValue(EditorState.Ready(
                    sourceImage = decoded,
                    workingImage = workingBitmap,
                    mask = mask,
                    composite = composite,
                    backgroundColor = bgColor,
                    layout = layout,
                    edgeRefiner = edgeRefiner
                ))

            } catch (e: Exception) {
                _state.postValue(EditorState.Error(
                    "Failed to process image: ${e.message}",
                    recoverable = true
                ))
                _event.postValue(EditorEvent.SegmentationFailed(uri))
            }
        }
    }

    /**
     * Changes the background color and updates the composite.
     */
    fun changeBackgroundColor(color: BackgroundColor) {
        val currentState = _state.value
        if (currentState is EditorState.Ready) {
            val newComposite = portraitProcessor.composite(
                currentState.sourceImage.bitmap,
                currentState.mask,
                color.color
            )
            currentState.composite.recycle()
            _state.value = currentState.copy(
                backgroundColor = color,
                composite = newComposite
            )
        }
    }

    /**
     * Updates the layout configuration.
     */
    fun updateLayout(layout: SheetLayout) {
        val currentState = _state.value
        if (currentState is EditorState.Ready) {
            _state.value = currentState.copy(layout = layout)
        }
    }

    /**
     * Applies edge refinements and updates the composite.
     */
    fun applyEdgeRefinements() {
        val currentState = _state.value
        if (currentState is EditorState.Ready) {
            val refinedMask = currentState.edgeRefiner.apply() ?: return
            currentState.mask.recycle()
            val newComposite = portraitProcessor.composite(
                currentState.sourceImage.bitmap,
                refinedMask,
                currentState.backgroundColor.color
            )
            currentState.composite.recycle()
            _state.value = currentState.copy(
                mask = refinedMask,
                composite = newComposite
            )
        }
    }

    /**
     * Navigates to the preview screen.
     */
    fun goToPreview() {
        val currentState = _state.value
        if (currentState is EditorState.Ready) {
            _event.postValue(EditorEvent.NavigateToPreview(currentState.layout))
        }
    }

    /**
     * Handles segmentation failure - offers retry, choose another, or use original.
     */
    fun retrySegmentation() {
        currentSourceUri?.let { startNewJob(it) }
    }

    fun useOriginalBackground() {
        val currentState = _state.value
        if (currentState is EditorState.Ready) {
            // Create a dummy mask (all foreground)
            val originalMask = Bitmap.createBitmap(
                currentState.sourceImage.bitmap.width,
                currentState.sourceImage.bitmap.height,
                Bitmap.Config.ALPHA_8
            ).apply { eraseColor(0xFFFFFFFF.toInt()) }
            
            currentState.mask.recycle()
            val newComposite = portraitProcessor.composite(
                currentState.sourceImage.bitmap,
                originalMask,
                currentState.backgroundColor.color
            )
            currentState.composite.recycle()
            _state.value = currentState.copy(
                mask = originalMask,
                composite = newComposite
            )
        }
    }

    private fun cleanupBitmaps() {
        currentSourceBitmap?.recycle()
        currentWorkingBitmap?.recycle()
        currentMask?.recycle()
        currentSourceBitmap = null
        currentWorkingBitmap = null
        currentMask = null
    }

    override fun onCleared() {
        super.onCleared()
        segmentationJob?.cancel()
        cleanupBitmaps()
        portraitProcessor.cleanupTempFiles()
        segmenter.close()
    }
}
