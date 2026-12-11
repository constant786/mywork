@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package `in`.murad.a4photosheet.ui.sheet

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.graphicsLayer

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import `in`.murad.a4photosheet.R
import `in`.murad.a4photosheet.presets.LayoutPreset
import `in`.murad.a4photosheet.presets.PresetViewModel
import `in`.murad.a4photosheet.sheet.SheetGeometry
import `in`.murad.a4photosheet.ui.sheet.SheetPreviewState
import `in`.murad.a4photosheet.ui.sheet.SheetPreviewViewModel

@Composable
fun SheetPreviewScreen(
    viewModel: SheetPreviewViewModel = viewModel(),
    presetViewModel: PresetViewModel = viewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.observeAsState(SheetPreviewState.Ready(
        layoutResult = SheetGeometry.LayoutResult(
            capacity = SheetGeometry.PageCapacity(0, 0, 0, 0.0, 0.0),
            pageCount = 0,
            totalPhotos = 0,
            positions = emptyList(),
            paperSize = SheetGeometry.PaperSize(0.0, 0.0),
            margins = SheetGeometry.Margins(0.0, 0.0, 0.0, 0.0),
            gaps = SheetGeometry.Gaps(0.0, 0.0)
        ),
        tileBitmap = android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
    ))
    val presets by presetViewModel.presets.observeAsState(emptyList())
    val showSaveDialog = remember { mutableStateOf(false) }
    val fileName = remember { mutableStateOf("photosheet_${System.currentTimeMillis()}.pdf") }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )

            when (val state = state) {
                is SheetPreviewState.Ready -> PreviewContent(
                    state = state,
                    onPageChange = { viewModel.setPage(it) },
                    onSavePdf = { showSaveDialog.value = true },
                    onSharePdf = { pdfUri -> viewModel.sharePdf(pdfUri) },
                    onLayoutChange = { layout -> viewModel.updateLayout(layout) },
                    presets = presets
                )
                is SheetPreviewState.Exporting -> ExportingScreen(progress = state.progress)
                is SheetPreviewState.ExportSuccess -> SuccessScreen(
                    message = state.message,
                    pdfUri = state.pdfUri,
                    onShare = { viewModel.sharePdf(state.pdfUri) },
                    onDone = { onBack() }
                )
                is SheetPreviewState.ExportError -> ErrorScreen(
                    message = state.message,
                    onRetry = { viewModel.exportPdf(fileName.value) },
                    onCancel = { onBack() }
                )
            }
        }

        if (showSaveDialog.value) {
            SavePdfDialog(
                onDismiss = { showSaveDialog.value = false },
                onSave = { name ->
                    fileName.value = name
                    viewModel.exportPdf(name)
                    showSaveDialog.value = false
                },
                initialFileName = fileName.value
            )
        }
    }
}

@Composable
fun PreviewContent(
    state: SheetPreviewState.Ready,
    onPageChange: (Int) -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: (android.net.Uri) -> Unit,
    onLayoutChange: (`in`.murad.a4photosheet.presets.SheetLayout) -> Unit,
    presets: List<LayoutPreset>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.layoutResult.pageCount > 1) {
            PageSelector(
                currentPage = state.currentPage,
                pageCount = state.layoutResult.pageCount,
                onPageChange = onPageChange
            )
        }

        PagePreview(
            tileBitmap = state.tileBitmap,
            layoutResult = state.layoutResult,
            currentPage = state.currentPage
        )

        CapacityInfo(
            capacity = state.layoutResult.capacity,
            pageCount = state.layoutResult.pageCount,
            totalPhotos = state.layoutResult.totalPhotos
        )

        Text(
            text = stringResource(R.string.print_tip),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            androidx.compose.material3.OutlinedButton(
                onClick = onSavePdf,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.save_pdf))
            }
            Button(
                onClick = { },
                modifier = Modifier.weight(1f),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(stringResource(R.string.share_pdf))
            }
        }

        androidx.compose.material3.OutlinedButton(
            onClick = { },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.layout_options))
        }
    }
}

@Composable
fun PageSelector(
    currentPage: Int,
    pageCount: Int,
    onPageChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        androidx.compose.material3.IconButton(onClick = { if (currentPage > 0) onPageChange(currentPage - 1) }) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.ChevronLeft,
                contentDescription = "Previous page"
            )
        }
        Text(
            text = stringResource(R.string.page, currentPage + 1, pageCount),
            fontSize = 16.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        androidx.compose.material3.IconButton(onClick = { if (currentPage < pageCount - 1) onPageChange(currentPage + 1) }) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.ChevronRight,
                contentDescription = "Next page"
            )
        }
    }
}

@Composable
fun PagePreview(
    tileBitmap: Bitmap,
    layoutResult: SheetGeometry.LayoutResult,
    currentPage: Int
) {
    val pagePositions = layoutResult.positions.filter { it.pageIndex == currentPage }
    val paperWidthPoints = SheetGeometry.mmToPoints(layoutResult.paperSize.widthMm)
    val paperHeightPoints = SheetGeometry.mmToPoints(layoutResult.paperSize.heightMm)
    val aspectRatio = paperWidthPoints / paperHeightPoints

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio.toFloat())
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .background(Color.White)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            pagePositions.forEach { pos ->
                val x = SheetGeometry.mmToPoints(pos.xMm)
                val y = SheetGeometry.mmToPoints(pos.yMm)
                val w = SheetGeometry.mmToPoints(pos.widthMm)
                val h = SheetGeometry.mmToPoints(pos.heightMm)

                androidx.compose.foundation.Image(
                    contentDescription = null,
                    bitmap = tileBitmap.asImageBitmap(),
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = (w / paperWidthPoints).toFloat()
                            scaleY = (h / paperHeightPoints).toFloat()
                            translationX = (x / paperWidthPoints).toFloat()
                            translationY = (y / paperHeightPoints).toFloat()
                        }
                        .fillMaxSize()
                )
            }
        }
    }
}
