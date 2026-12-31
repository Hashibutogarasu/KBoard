package com.karasu256.kboard.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.ui.theme.KBoardTheme
import kotlinx.coroutines.delay

@Composable
internal fun BoxScope.KeyboardNotice(message: String?, onTimeout: () -> Unit) {
    val timeout by rememberUpdatedState(onTimeout)
    var shown by remember { mutableStateOf("") }
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        shown = message
        delay(1500)
        timeout()
    }
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedVisibility(
        visible = message != null,
        modifier = Modifier.align(Alignment.Center),
        enter = fadeIn(effects),
        exit = fadeOut(effects),
    ) {
        Box(
            Modifier
                .background(KBoardTheme.colors.popup, MaterialTheme.shapes.large)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(shown, color = KBoardTheme.colors.popupContent, style = MaterialTheme.typography.titleMedium)
        }
    }
}
