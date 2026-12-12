package com.ios26.suite.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.ios26.suite.ui.theme.LocalBackdrop

/** Full-bleed wallpaper from the suite's wallpaper engine; [blurAlpha] cross-fades to the blurred copy. */
@Composable
fun WallpaperImage(modifier: Modifier = Modifier, blurAlpha: Float = 0f, scale: Float = 1f, offsetX: Float = 0f) {
    val b = LocalBackdrop.current
    Box(modifier.fillMaxSize().background(Color.Black)) {
        if (b != null) {
            Image(
                b.sharp, null,
                Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = offsetX },
                contentScale = ContentScale.Crop,
            )
            if (blurAlpha > 0.01f) {
                Image(
                    b.blurred, null,
                    Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = offsetX; alpha = blurAlpha },
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}
