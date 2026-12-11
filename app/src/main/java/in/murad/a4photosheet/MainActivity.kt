package `in`.murad.a4photosheet

import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.LaunchedEffect
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import `in`.murad.a4photosheet.presets.LayoutPreset
import `in`.murad.a4photosheet.presets.PresetViewModel
import `in`.murad.a4photosheet.ui.editor.EditorScreen
import `in`.murad.a4photosheet.ui.editor.EditorViewModel
import `in`.murad.a4photosheet.ui.sheet.SheetPreviewScreen
import `in`.murad.a4photosheet.ui.sheet.SheetPreviewViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { editorViewModel.startNewJob(it) }
    }

    private lateinit var editorViewModel: EditorViewModel
    private lateinit var previewViewModel: SheetPreviewViewModel
    private lateinit var presetViewModel: PresetViewModel

    private var currentScreen by mutableStateOf(Screen.EDITOR)

    private enum class Screen {
        EDITOR, PREVIEW
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            androidx.compose.material3.MaterialTheme {
                val app = (applicationContext as A4PhotoSheetApplication)
                val factory = ViewModelFactory(app)

                editorViewModel = ViewModelProvider(this, factory).get(EditorViewModel::class.java)
                previewViewModel = ViewModelProvider(this, factory).get(SheetPreviewViewModel::class.java)
                presetViewModel = ViewModelProvider(this, factory).get(PresetViewModel::class.java)

                // Observe editor events
                val editorEvent by editorViewModel.event.observeAsState(null)
                LaunchedEffect(editorEvent) { editorEvent?.let { handleEditorEvent(it) } }

                // Observe preview events
                val previewEvent by previewViewModel.event.observeAsState(null)
                LaunchedEffect(previewEvent) { previewEvent?.let { handlePreviewEvent(it) } }

                // Observe preset events
                val presetEvent by presetViewModel.event.observeAsState(null)
                LaunchedEffect(presetEvent) { presetEvent?.let { handlePresetEvent(it) } }

                when (currentScreen) {
                    Screen.EDITOR -> EditorScreen(
                        viewModel = editorViewModel,
                        onPickImage = { pickImageLauncher.launch("image/*") }
                    )
                    Screen.PREVIEW -> SheetPreviewScreen(
                        viewModel = previewViewModel,
                        presetViewModel = presetViewModel,
                        onBack = { currentScreen = Screen.EDITOR }
                    )
                }
            }
        }
    }

    private fun handleEditorEvent(event: `in`.murad.a4photosheet.ui.editor.EditorEvent) {
        when (event) {
            is `in`.murad.a4photosheet.ui.editor.EditorEvent.NavigateToPreview -> {
                // Get the composed bitmap from editor state
                val editorState = editorViewModel.state.value
                if (editorState is `in`.murad.a4photosheet.ui.editor.EditorState.Ready) {
                    previewViewModel.initialize(
                        composedBitmap = editorState.composite,
                        mask = editorState.mask,
                        bgColor = editorState.backgroundColor.color,
                        layout = editorState.layout
                    )
                    currentScreen = Screen.PREVIEW
                }
            }
            is `in`.murad.a4photosheet.ui.editor.EditorEvent.ShowError -> {
                // Show toast
            }
            is `in`.murad.a4photosheet.ui.editor.EditorEvent.SegmentationFailed -> {
                // State already shows error with recovery options
            }
        }
        editorViewModel.consumeEvent() // Consume
    }

    private fun handlePreviewEvent(event: `in`.murad.a4photosheet.ui.sheet.SheetPreviewEvent) {
        when (event) {
            is `in`.murad.a4photosheet.ui.sheet.SheetPreviewEvent.NavigateBack -> {
                currentScreen = Screen.EDITOR
            }
            is `in`.murad.a4photosheet.ui.sheet.SheetPreviewEvent.ShowToast -> {
                // Show toast
            }
        }
        previewViewModel.consumeEvent() // Consume
    }

    private fun handlePresetEvent(event: PresetViewModel.PresetEvent) {
        when (event) {
            is PresetViewModel.PresetEvent.PresetSaved -> {
                // Show toast
            }
            is PresetViewModel.PresetEvent.PresetDeleted -> {
                // Show toast
            }
            is PresetViewModel.PresetEvent.Error -> {
                // Show toast
            }
        }
        presetViewModel.consumeEvent() // Consume
    }

    private class ViewModelFactory(
        private val app: A4PhotoSheetApplication
    ) : ViewModelProvider.Factory {
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return when (modelClass) {
                EditorViewModel::class.java -> EditorViewModel(
                    app, app.getPortraitProcessor(), app.getSegmenter()
                ) as T
                SheetPreviewViewModel::class.java -> SheetPreviewViewModel(
                    app, `in`.murad.a4photosheet.export.PdfExporter(app), app.getPortraitProcessor()
                ) as T
                PresetViewModel::class.java -> PresetViewModel(app) as T
                else -> throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
    }
}
