@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package `in`.murad.a4photosheet.ui.editor

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.graphicsLayer

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import `in`.murad.a4photosheet.R
import `in`.murad.a4photosheet.presets.BackgroundColor as PresetBackgroundColor
import `in`.murad.a4photosheet.presets.LayoutPreset
import `in`.murad.a4photosheet.presets.PhotoSize
import `in`.murad.a4photosheet.presets.SheetLayout
import `in`.murad.a4photosheet.ui.editor.EditorState
import `in`.murad.a4photosheet.ui.editor.EditorViewModel

@Composable
fun EditorScreen(
    viewModel: EditorViewModel = viewModel(),
    onPickImage: () -> Unit
) {
    val state by viewModel.state.observeAsState(EditorState.Idle())
    val showRefineDialog = remember { mutableStateOf(false) }
    val showLayoutDialog = remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )

            when (val state = state) {
                is EditorState.Idle -> IdleScreen(onPickImage = onPickImage)
                is EditorState.Loading -> LoadingScreen(progress = state.progress)
                is EditorState.Ready -> ReadyScreen(
                    state = state,
                    onBackgroundColorChange = { color -> viewModel.changeBackgroundColor(color) },
                    onLayoutChange = { layout -> viewModel.updateLayout(layout) },
                    onRefineEdges = { showRefineDialog.value = true },
                    onLayoutOptions = { showLayoutDialog.value = true },
                    onPreviewSheet = { viewModel.goToPreview() },
                    onRotate = { },
                    onResetCrop = { }
                )
                is EditorState.Error -> ErrorScreen(
                    message = state.message,
                    recoverable = state.recoverable,
                    onRetry = { viewModel.retrySegmentation() },
                    onChooseAnother = { onPickImage() },
                    onUseOriginal = { viewModel.useOriginalBackground() }
                )
            }
        }

        if (showRefineDialog.value) {
            RefineEdgesDialog(
                onDismiss = { showRefineDialog.value = false },
                onApply = { viewModel.applyEdgeRefinements() }
            )
        }

        if (showLayoutDialog.value) {
            LayoutOptionsDialog(
                onDismiss = { showLayoutDialog.value = false },
                onLayoutChange = { layout -> viewModel.updateLayout(layout) }
            )
        }
    }
}

@Composable
fun IdleScreen(onPickImage: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            androidx.compose.material3.Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.AddAPhoto,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(96.dp)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
            Text(
                text = stringResource(R.string.choose_photo),
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
            Text(
                text = stringResource(R.string.choose_photo_description),
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(24.dp))
            Button(
                onClick = onPickImage,
                modifier = Modifier.padding(horizontal = 32.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(stringResource(R.string.choose_photo), fontSize = 18.sp)
            }
        }
    }
}

@Composable
fun LoadingScreen(progress: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                progress = progress
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
            Text(
                text = stringResource(R.string.processing),
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
            Text(
                text = stringResource(R.string.processing_description),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ReadyScreen(
    state: EditorState.Ready,
    onBackgroundColorChange: (PresetBackgroundColor) -> Unit,
    onLayoutChange: (SheetLayout) -> Unit,
    onRefineEdges: () -> Unit,
    onLayoutOptions: () -> Unit,
    onPreviewSheet: () -> Unit,
    onRotate: () -> Unit,
    onResetCrop: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BeforeAfterView(
            beforeBitmap = state.sourceImage.bitmap,
            afterBitmap = state.composite
        )

        BackgroundColorSwatches(
            currentColor = state.backgroundColor,
            onColorChange = onBackgroundColorChange
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            androidx.compose.material3.OutlinedButton(
                onClick = onRefineEdges,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.refine_edges))
            }
            androidx.compose.material3.OutlinedButton(
                onClick = onLayoutOptions,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.layout_options))
            }
        }

        Button(
            onClick = onPreviewSheet,
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text(stringResource(R.string.preview_sheet), fontSize = 18.sp)
        }
    }
}

@Composable
fun ErrorScreen(
    message: String,
    recoverable: Boolean,
    onRetry: () -> Unit,
    onChooseAnother: () -> Unit,
    onUseOriginal: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            androidx.compose.material3.Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(64.dp)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
            Text(
                text = stringResource(R.string.segmentation_failed),
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.error
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
            Text(
                text = message,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(24.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.retry))
                }
                Button(onClick = onChooseAnother, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.choose_another))
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = onUseOriginal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.use_original))
                }
            }
        }
    }
}
