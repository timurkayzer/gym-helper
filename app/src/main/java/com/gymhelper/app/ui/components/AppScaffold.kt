package com.gymhelper.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymhelper.app.R
import com.gymhelper.app.ui.theme.Gutter
import com.gymhelper.app.ui.theme.PillShape

/**
 * Standard screen frame with the design's top bar: a round tonal back button, the
 * title and a hairline below. With [showBackground] the gym photo is drawn behind.
 * When [backLocked] the back button is replaced by a lock (during a workout).
 */
@Composable
fun AppScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    backEnabled: Boolean = true,
    backLocked: Boolean = false,
    showBackground: Boolean = true,
    showDivider: Boolean = true,
    titleStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scaffold = @Composable {
        Scaffold(
            containerColor = if (showBackground) Color.Transparent else MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                GymTopBar(
                    title = title,
                    onBack = onBack,
                    backEnabled = backEnabled,
                    backLocked = backLocked,
                    showDivider = showDivider,
                    titleStyle = titleStyle,
                    actions = actions,
                )
            },
            floatingActionButton = floatingActionButton,
            bottomBar = bottomBar,
            content = content,
        )
    }
    if (showBackground) ScreenBackground(style = BackgroundStyle.Flat) { scaffold() } else scaffold()
}

@Composable
private fun GymTopBar(
    title: String,
    onBack: (() -> Unit)?,
    backEnabled: Boolean,
    backLocked: Boolean,
    showDivider: Boolean,
    titleStyle: TextStyle,
    actions: @Composable RowScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Gutter.md, end = Gutter.sm, top = Gutter.md, bottom = Gutter.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Gutter.sm),
        ) {
            when {
                backLocked -> Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(PillShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = stringResource(R.string.cd_back_locked),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                onBack != null -> RoundIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                    enabled = backEnabled,
                )
            }
            Text(
                title,
                style = titleStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Gutter.xs),
                content = actions,
            )
        }
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        }
    }
}

@Composable
fun ScreenPadding(
    padding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.fillMaxSize().padding(padding)) {
        content()
    }
}
