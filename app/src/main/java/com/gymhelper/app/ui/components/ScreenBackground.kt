package com.gymhelper.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.gymhelper.app.R
import com.gymhelper.app.ui.theme.GymHelperTheme

/** Average tone of the gym photo (#464344), semi-transparent, to mute it evenly. */
private val BackgroundOverlay = Color(0xFF464344).copy(alpha = 0.6f)

/**
 * Full-screen gym photo behind [content]. The photo is dark, so content always uses
 * the dark color scheme, and a grey overlay keeps text readable.
 */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    GymHelperTheme(darkTheme = true) {
        Box(modifier = modifier.fillMaxSize()) {
            Image(
                painter = painterResource(R.drawable.gym_background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BackgroundOverlay),
            )
            content()
        }
    }
}
