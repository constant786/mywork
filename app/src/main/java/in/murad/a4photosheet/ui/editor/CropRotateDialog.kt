@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package `in`.murad.a4photosheet.ui.editor

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.graphicsLayer

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Matrix as ComposeMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.murad.a4photosheet.R
import `in`.murad.a4photosheet.presets.PhotoSize
import `in`.murad.a4photosheet.presets.SheetLayout

@Composable
fun CropRotateDialog(
    sourceBitmap: Bitmap,
    photoSize: PhotoSize,
    onConfirm: (RectF, Float) -> Unit,
    onDismiss: () -> Unit
) {
    // Crop rect in source bitmap coordinates (0..1 normalized)
    var cropRect by remember { mutableStateOf(RectF(0f, 0f, 1f, 1f)) }
    var rotationDegrees by remember { mutableStateOf(0f) }
    var transformMatrix by remember { mutableStateOf(Matrix()) }

    val aspectRatio = photoSize.aspectRatio

    // Initialize transform matrix
    val initMatrix = remember { Matrix() }
    if (transformMatrix.isIdentity()) {
        // Start with centered crop that fills the aspect ratio
        val srcW = sourceBitmap.width.toFloat()
        val srcH = sourceBitmap.height.toFloat()
        val srcAspect = srcW / srcH
        
        if (srcAspect > aspectRatio) {
            // Source is wider - crop horizontally
            val cropW = srcH * aspectRatio.toFloat()
            val left = (srcW - cropW) / 2f
            cropRect.set(left / srcW, 0f, (left + cropW) / srcW, 1f)
        } else {
            // Source is taller - crop vertically
            val cropH = srcW / aspectRatio.toFloat()
            val top = (srcH - cropH) / 2f
            cropRect.set(0f, top / srcH, 1f, (top + cropH) / srcH)
        }
    }

    // Calculate display matrix for the image
    val displayMatrix = remember(cropRect, rotationDegrees) {
        val m = Matrix()
        val srcW = sourceBitmap.width.toFloat()
        val srcH = sourceBitmap.height.toFloat()
        
        // Translate to crop center, rotate, translate back
        val cx = (cropRect.left + cropRect.right) / 2f * srcW
        val cy = (cropRect.top + cropRect.bottom) / 2f * srcH
        m.postTranslate(-cx, -cy)
        m.postRotate(rotationDegrees)
        m.postTranslate(cx, cy)
        m
    }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.crop_and_rotate)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .width(300.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Crop preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio.toFloat())
                        .background(Color.Black)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                ) {
                    androidx.compose.foundation.Image(
                    contentDescription = null,
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val m = ComposeMatrix()
                                val srcW = sourceBitmap.width.toFloat()
                                val srcH = sourceBitmap.height.toFloat()
                                
                                // Apply crop
                                val cropLeft = cropRect.left * srcW
                                val cropTop = cropRect.top * srcH
                                val cropRight = cropRect.right * srcW
                                val cropBottom = cropRect.bottom * srcH
                                val cropWidth = cropRight - cropLeft
                                val cropHeight = cropBottom - cropTop
                                
                                // Transform: translate to crop, scale to view
                                this.scaleX = 300f / cropWidth
                                this.scaleY = 300f / cropHeight
                                this.translationX = -cropLeft * (300f / cropWidth)
                                this.translationY = -cropTop * (300f / cropHeight)
                            }
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    )

                    // Crop overlay handles
                    CropOverlay(
                        cropRect = cropRect,
                        onCropChange = { cropRect = it },
                        aspectRatio = aspectRatio
                    )
                }

                // Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f }) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.RotateRight,
                            contentDescription = stringResource(R.string.rotate_90)
                        )
                    }
                    androidx.compose.material3.OutlinedButton(
                        onClick = { 
                            // Reset to default crop
                            val srcW = sourceBitmap.width.toFloat()
                            val srcH = sourceBitmap.height.toFloat()
                            val srcAspect = srcW / srcH
                            if (srcAspect > aspectRatio) {
                                val cropW = srcH * aspectRatio.toFloat()
                                val left = (srcW - cropW) / 2f
                                cropRect.set(left / srcW, 0f, (left + cropW) / srcW, 1f)
                            } else {
                                val cropH = srcW / aspectRatio.toFloat()
                                val top = (srcH - cropH) / 2f
                                cropRect.set(0f, top / srcH, 1f, (top + cropH) / srcH)
                            }
                            rotationDegrees = 0f
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.reset_crop))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(cropRect, rotationDegrees); onDismiss() }) {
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
fun CropOverlay(
    cropRect: RectF,
    onCropChange: (RectF) -> Unit,
    aspectRatio: Double
) {
    // Simplified crop overlay - in a real implementation, this would have
    // draggable corners and edges
    Box(modifier = Modifier.fillMaxSize()) {
        // This is a placeholder - real implementation would use
        // gesture detection to allow drag/resize of crop rect
    }
}
