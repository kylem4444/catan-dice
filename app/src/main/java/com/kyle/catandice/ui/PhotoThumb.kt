package com.kyle.catandice.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.io.File

@Composable
fun PhotoThumb(
    source: Any,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val key = when (source) {
        is Uri -> source.toString()
        is File -> source.absolutePath
        else -> source.toString()
    }
    val image = remember(key) {
        val bitmap = when (source) {
            is Uri -> context.contentResolver.openInputStream(source)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, thumbOptions())
            }
            is File -> if (source.exists()) {
                BitmapFactory.decodeFile(source.absolutePath, thumbOptions())
            } else {
                null
            }
            else -> null
        }
        bitmap?.asImageBitmap()
    }
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = contentDescription,
            modifier = modifier.clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(modifier)
    }
}

@Composable
fun PhotoViewer(source: Any, onClose: () -> Unit) {
    val context = LocalContext.current
    val key = when (source) {
        is Uri -> source.toString()
        is File -> source.absolutePath
        else -> source.toString()
    }
    val image = remember(key) {
        val bitmap = when (source) {
            is Uri -> context.contentResolver.openInputStream(source)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, viewerOptions())
            }
            is File -> if (source.exists()) BitmapFactory.decodeFile(source.absolutePath, viewerOptions()) else null
            else -> null
        }
        bitmap?.asImageBitmap()
    }
    var scale by remember(key) { mutableFloatStateOf(1f) }
    var offset by remember(key) { mutableStateOf(Offset.Zero) }
    var viewSize by remember(key) { mutableStateOf(IntSize.Zero) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .onSizeChanged { viewSize = it },
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "Game photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(key) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val next = (scale * zoom).coerceIn(1f, 6f)
                            scale = next
                            if (next <= 1f) {
                                offset = Offset.Zero
                            } else {
                                val maxX = viewSize.width * (next - 1f) / 2f
                                val maxY = viewSize.height * (next - 1f) / 2f
                                offset = Offset(
                                    (offset.x + pan.x).coerceIn(-maxX, maxX),
                                    (offset.y + pan.y).coerceIn(-maxY, maxY),
                                )
                            }
                        }
                    }
                    .pointerInput(key) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                            },
                        )
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
        }
        TextButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        ) {
            Text("Close", color = Color.White)
        }
    }
}

private fun viewerOptions() = BitmapFactory.Options().apply { inSampleSize = 2 }

private fun thumbOptions() = BitmapFactory.Options().apply { inSampleSize = 4 }
