package com.gymhelper.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.gymhelper.app.R

enum class BackgroundStyle {
    /** Home: the photo shows at the top and fades into the surface, per the design. */
    Gradient,

    /** Lists and day screens: an even, strong scrim so cards stay readable. */
    Flat,
}

/** The user's gym photo behind [content], under a scrim in the current theme's surface color. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    style: BackgroundStyle = BackgroundStyle.Gradient,
    content: @Composable () -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    Box(modifier = modifier.fillMaxSize().background(surface)) {
        Image(
            painter = painterResource(R.drawable.gym_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        val scrim = when (style) {
            BackgroundStyle.Gradient -> Brush.verticalGradient(
                0f to surface.copy(alpha = 0.40f),
                0.55f to surface.copy(alpha = 0.85f),
                1f to surface,
            )
            BackgroundStyle.Flat -> Brush.verticalGradient(
                0f to surface.copy(alpha = 0.80f),
                1f to surface.copy(alpha = 0.92f),
            )
        }
        Box(modifier = Modifier.fillMaxSize().background(scrim))
        content()
    }
}
