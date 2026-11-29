package com.kyle.catandice.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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

private fun thumbOptions() = BitmapFactory.Options().apply { inSampleSize = 4 }
