package com.gymhelper.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Timer and trend colors, taken from the current theme. */
object SessionColors {
    /** Plenty of time left; weight went up. */
    val go: Color @Composable get() = GymTheme.colors.success

    /** Half the time gone; pauses. */
    val caution: Color @Composable get() = GymTheme.colors.warning

    /** The last 10 % of the time; weight went down. */
    val stop: Color @Composable get() = MaterialTheme.colorScheme.error
}
