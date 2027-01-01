package com.gymhelper.app.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymhelper.app.R
import com.gymhelper.app.ui.theme.Gutter
import com.gymhelper.app.ui.theme.PillShape
import kotlinx.coroutines.withTimeoutOrNull

private const val HOLD_MS = 3000L
private const val POLL_MS = 32L

@Composable
fun HoldToStopButton(
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onStopUpdated by rememberUpdatedState(onStop)
    var holdProgress by remember { mutableFloatStateOf(0f) }

    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    val startedAt = System.currentTimeMillis()
                    try {
                        while (true) {
                            val elapsed = System.currentTimeMillis() - startedAt
                            holdProgress = (elapsed / HOLD_MS.toFloat()).coerceIn(0f, 1f)

                            if (elapsed >= HOLD_MS) {
                                holdProgress = 0f
                                onStopUpdated()
                                return@awaitEachGesture
                            }

                            val releasedEarly = withTimeoutOrNull(POLL_MS) {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val stillPressed = event.changes.any {
                                        it.id == pointerId && it.pressed
                                    }
                                    if (!stillPressed) {
                                        return@withTimeoutOrNull true
                                    }
                                }
                            }
                            if (releasedEarly == true) {
                                return@awaitEachGesture
                            }
                        }
                    } finally {
                        holdProgress = 0f
                    }
                }
            },
        shape = PillShape,
        color = scheme.errorContainer.copy(alpha = 0.6f),
        contentColor = scheme.onErrorContainer,
        border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.3f)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // The pill fills with red while held; release early to cancel.
            if (holdProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(holdProgress)
                        .background(scheme.error.copy(alpha = 0.35f)),
                )
            }
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = Gutter.md),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.StopCircle,
                    contentDescription = null,
                    tint = scheme.error,
                    modifier = Modifier.size(20.dp).padding(end = 0.dp),
                )
                Box(Modifier.size(Gutter.sm))
                Text(
                    stringResource(if (holdProgress > 0f) R.string.keep_holding else R.string.hold_to_stop),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
