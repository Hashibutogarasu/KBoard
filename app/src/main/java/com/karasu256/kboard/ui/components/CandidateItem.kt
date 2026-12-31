package com.karasu256.kboard.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import com.karasu256.kboard.R
import com.karasu256.kboard.data.Suggestion
import com.karasu256.kboard.ui.theme.KBoardTheme
import com.karasu256.kboard.ui.theme.KeyboardFonts.twemoji
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

private val SnapDistance = 20.dp
private val GapHeight = 48.dp
private const val MagneticPull = 0.12f

@Composable
internal fun CandidateItem(
    suggestion: Suggestion,
    onSelect: () -> Unit,
    onPrioritize: ((Int) -> Unit)?,
) {
    var open by remember { mutableStateOf(false) }
    var drag by remember { mutableFloatStateOf(0f) }
    var direction by remember { mutableStateOf(0) }
    val prioritize by rememberUpdatedState(onPrioritize)
    val gesture = if (onPrioritize == null) Modifier else Modifier.pointerInput(suggestion) {
        val snap = SnapDistance.toPx()
        detectDragGesturesAfterLongPress(
            onDragStart = {
                drag = 0f
                direction = 0
                open = true
            },
            onDrag = { change, amount ->
                change.consume()
                drag += amount.y
                direction = if (abs(drag) < snap) 0 else -drag.sign.toInt()
            },
            onDragEnd = {
                open = false
                if (direction != 0) prioritize?.invoke(direction)
            },
            onDragCancel = { open = false },
        )
    }
    Box(
        Modifier.fillMaxHeight().clickable(onClick = onSelect).then(gesture).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(suggestion.text, fontFamily = twemoji, maxLines = 1)
        PriorityPopup(open, direction, drag)
    }
}

@Composable
private fun PriorityPopup(open: Boolean, direction: Int, drag: Float) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(open) {
        if (open) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    LaunchedEffect(direction) {
        if (open && direction != 0) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = open
    if (!visibility.currentState && !visibility.targetState) return

    val motion = MaterialTheme.motionScheme
    val spatial = motion.fastSpatialSpec<Float>()
    val effects = motion.fastEffectsSpec<Float>()
    val transition = rememberTransition(visibility, label = "PriorityPopup")
    val scale by transition.animateFloat({ spatial }, label = "scale") { if (it) 1f else 0.6f }
    val alpha by transition.animateFloat({ effects }, label = "alpha") { if (it) 1f else 0f }

    Popup(alignment = Alignment.Center) {
        Column(
            Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha.coerceIn(0f, 1f)
                }
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(GapHeight),
        ) {
            PriorityOption(R.string.raise_priority, Icons.Rounded.KeyboardArrowUp, direction > 0, drag)
            PriorityOption(R.string.lower_priority, Icons.Rounded.KeyboardArrowDown, direction < 0, drag)
        }
    }
}

@Composable
private fun PriorityOption(label: Int, icon: ImageVector, selected: Boolean, drag: Float) {
    val colors = KBoardTheme.colors
    val motion = MaterialTheme.motionScheme
    val container by animateColorAsState(
        if (selected) colors.highlight else colors.popup, motion.fastEffectsSpec(), label = "container",
    )
    val content by animateColorAsState(
        if (selected) colors.highlightContent else colors.popupContent, motion.fastEffectsSpec(), label = "content",
    )
    val pull by animateFloatAsState(
        if (selected) drag * MagneticPull else 0f, motion.fastSpatialSpec(), label = "pull",
    )
    Surface(
        modifier = Modifier.offset { IntOffset(0, pull.roundToInt()) },
        shape = MaterialTheme.shapes.large,
        color = container,
        contentColor = content,
        shadowElevation = 3.dp,
    ) {
        Row(
            Modifier.height(48.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null)
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}
