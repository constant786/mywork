@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package `in`.murad.a4photosheet.ui.editor

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import `in`.murad.a4photosheet.R
import `in`.murad.a4photosheet.presets.BackgroundColor as PresetBackgroundColor
import `in`.murad.a4photosheet.presets.SheetLayout
import `in`.murad.a4photosheet.ui.editor.EditorState

@Composable
fun BeforeAfterView(beforeBitmap: Bitmap, afterBitmap: Bitmap) {
    var showBefore by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            androidx.compose.foundation.Image(
                    contentDescription = null,
                bitmap = afterBitmap.asImageBitmap(),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            )

            if (showBefore) {
                androidx.compose.foundation.Image(
                    contentDescription = null,
                    bitmap = beforeBitmap.asImageBitmap(),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .alpha(0.7f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .clickable { showBefore = !showBefore }
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = if (showBefore) "Original" else "Cutout",
                    color = Color.White,
                    fontSize = 14.sp,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun BackgroundColorSwatches(
    currentColor: PresetBackgroundColor,
    onColorChange: (PresetBackgroundColor) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.background_color),
            fontSize = 16.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PresetBackgroundColor.BUILT_IN_COLORS.forEach { color ->
                ColorSwatch(
                    color = color,
                    isSelected = color.id == currentColor.id,
                    onClick = { onColorChange(color) }
                )
            }
        }
    }
}

@Composable
fun ColorSwatch(
    color: PresetBackgroundColor,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val swatchSize = 64.dp
    val borderWidth = if (isSelected) 4.dp else 0.dp

    Card(
        modifier = Modifier
            .size(swatchSize)
            .border(borderWidth, MaterialTheme.colorScheme.primary)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .fillMaxWidth(0.3f),
        onClick = onClick,
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = Color(color.color)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = color.label,
                color = if (Color(color.color).luminance() > 0.5) Color.Black else Color.White,
                fontSize = 12.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
            )

            if (isSelected) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Check,
                    contentDescription = stringResource(R.string.selected),
                    tint = if (Color(color.color).luminance() > 0.5) Color.Black else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun RefineEdgesDialog(
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.refine_edges)) },
        text = { Text("Brush-based edge refinement with erase/restore, adjustable size, undo, and reset. Implementation pending.") },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { onApply(); onDismiss() }) {
                Text(stringResource(R.string.done))
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun LayoutOptionsDialog(
    onDismiss: () -> Unit,
    onLayoutChange: (SheetLayout) -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.layout_options)) },
        text = { Text("Photo size, paper orientation, margins, gaps, cut marks, quantity. Implementation pending.") },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.done))
            }
        }
    )
}
