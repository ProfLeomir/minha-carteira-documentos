package com.leomir.minhacarteira.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.leomir.minhacarteira.data.DocumentRenderer
import com.leomir.minhacarteira.data.ViewerPage
import java.io.File
import kotlin.math.abs

@Composable
fun DocumentPagePreview(
    file: File,
    page: ViewerPage,
    targetMaxDimension: Int = 1200,
    rotationDegrees: Float = 0f,
    enableZoom: Boolean = false,
    backgroundColor: Color = Color(0xFFF0F3F8),
    onSingleTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(file.absolutePath, page.pageIndex, targetMaxDimension) {
        mutableStateOf<Bitmap?>(null)
    }
    var loadFailed by remember(file.absolutePath, page.pageIndex) {
        mutableStateOf(false)
    }

    LaunchedEffect(file.absolutePath, file.lastModified(), page.pageIndex, targetMaxDimension) {
        loadFailed = false
        val rendered = DocumentRenderer.renderPage(
            file = file,
            type = page.attachment.type,
            pageIndex = page.pageIndex,
            targetMaxDimension = targetMaxDimension
        )
        bitmap = rendered
        loadFailed = rendered == null
    }

    var scale by remember(page, rotationDegrees) { mutableFloatStateOf(1f) }
    var offset by remember(page, rotationDegrees) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .background(backgroundColor)
            .onSizeChanged { containerSize = it }
            .then(
                if (enableZoom) {
                    Modifier
                        .pointerInput(page) {
                            detectTapGestures(
                                onTap = { onSingleTap?.invoke() },
                                onDoubleTap = {
                                    if (scale > 1.1f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.6f
                                    }
                                }
                            )
                        }
                        .pointerInput(page) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                    val pointerCount = event.changes.count { it.pressed }

                                    if (pointerCount > 1 || scale > 1.02f) {
                                        val newScale = (scale * zoomChange).coerceIn(1f, 5f)
                                        val maxX = ((containerSize.width * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                                        val maxY = ((containerSize.height * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                                        val newOffset = if (newScale <= 1.02f) {
                                            Offset.Zero
                                        } else {
                                            Offset(
                                                x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                                y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                            )
                                        }
                                        scale = newScale
                                        offset = newOffset

                                        // Only consume gestures when pinching or actively zoomed so pager swipe works at 1x
                                        if (pointerCount > 1 || abs(centroidSize) > 0f || scale > 1.02f) {
                                            event.changes.forEach { change ->
                                                if (change.positionChanged()) {
                                                    change.consume()
                                                }
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                } else {
                    if (onSingleTap != null) {
                        Modifier.pointerInput(page) {
                            detectTapGestures(onTap = { onSingleTap() })
                        }
                    } else Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val currentBitmap = bitmap
        when {
            currentBitmap != null -> {
                Image(
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = page.displayTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                            rotationZ = rotationDegrees
                        }
                )
            }

            loadFailed -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BrokenImage,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Não foi possível carregar este arquivo",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }

            else -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    strokeWidth = 3.dp
                )
            }
        }
    }
}
