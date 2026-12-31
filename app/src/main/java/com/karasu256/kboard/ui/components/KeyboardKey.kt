package com.karasu256.kboard.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.karasu256.kboard.R
import com.karasu256.kboard.data.Key as DriverKey

@Composable
internal fun RowScope.KeyboardKey(
    accent: Boolean = false,
    pill: Boolean = false,
    weight: Float = 1f,
    background: Color? = null,
    flickLabels: String? = null,
    onText: ((DriverKey.Text) -> Unit)? = null,
    hold: Boolean = false,
    onSwipeLeft: (() -> Unit)? = null,
    onRelease: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var direction by remember { mutableStateOf<FlickDirection?>(null) }
    val release by rememberUpdatedState<(FlickDirection) -> Unit> { selected ->
        if (selected == FlickDirection.Left && onSwipeLeft != null) {
            onSwipeLeft()
        } else if (flickLabels != null) {
            onText?.invoke(DriverKey.Text(flickLabels[selected.ordinal].toString()))
        } else onRelease?.invoke()
    }
    Surface(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .trackFlick(flickLabels != null, onSwipeLeft != null, hold, { release(it) }) { direction = it }
            .semantics {
                if (onText != null || onRelease != null) {
                    onClick {
                        release(FlickDirection.Center)
                        true
                    }
                }
            },
        shape = if (pill) CircleShape else RoundedCornerShape(7.dp),
        color = background ?: if (accent) colors.secondaryContainer else colors.surfaceContainerHighest,
        contentColor = if (accent) colors.onSecondaryContainer else colors.onSurface,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().keyHighlight(
                if (onSwipeLeft != null && direction != null) FlickDirection.Center else direction,
                colors.onSurface, colors.primary,
            ),
            contentAlignment = Alignment.Center,
        ) {
            content()
            if (flickLabels != null) {
                direction?.let { FlickPreview(flickLabels, it) }
            } else if (onSwipeLeft != null && direction == FlickDirection.Left) {
                val offset = with(LocalDensity.current) { 40.dp.roundToPx() }
                Popup(Alignment.TopCenter, IntOffset(0, -offset)) {
                    Surface(
                        modifier = Modifier.size(56.dp, 40.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.erase), fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}
