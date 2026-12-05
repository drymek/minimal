package com.minimal.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.minimal.launcher.apps.AppKey
import com.minimal.launcher.AppsApi

val Grayscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
fun GrayImage(bitmap: ImageBitmap, modifier: Modifier = Modifier) {
    Image(bitmap, null, modifier, contentScale = ContentScale.Crop, colorFilter = Grayscale)
}

@Composable
fun AppIcon(key: AppKey, repo: AppsApi, modifier: Modifier = Modifier) {
    val icon by produceState<ImageBitmap?>(null, key) { value = repo.icon(key) }
    Box(modifier) {
        icon?.let { Image(it, null, Modifier.fillMaxSize(), colorFilter = Grayscale) }
    }
}
