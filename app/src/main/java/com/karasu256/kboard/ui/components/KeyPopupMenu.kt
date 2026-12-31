package com.karasu256.kboard.ui.components

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.karasu256.kboard.ui.theme.KBoardTheme
import kotlin.math.floor
import kotlin.math.roundToInt

internal data class PopupItem(
    val label: String,
    val icon: ImageVector? = null,
    val onSelect: () -> Unit,
)

private val ItemSize = 48.dp
private val ContainerPadding = 4.dp
private val MenuGap = 4.dp
private val ShadowPadding = 8.dp
private const val MagneticPull = 0.24f

internal class KeyMenuState(
    private val windowWidth: Float,
    private val itemWidth: Float,
    private val padding: Float,
) {
    var anchor = Rect.Zero
    var visible by mutableStateOf(false)
        private set
    var selected by mutableIntStateOf(0)
        private set
    var pull by mutableFloatStateOf(0f)
        private set
    var left = 0f
        private set
    var order = emptyList<Int>()
        private set
    private var defaultSlot = 0
    private var startX = 0f

    fun open(x: Float, count: Int) {
        val width = itemWidth * count
        left = (anchor.center.x - width / 2)
            .coerceIn(padding, (windowWidth - width - padding).coerceAtLeast(padding))
        defaultSlot = floor((anchor.center.x - left) / itemWidth).toInt().coerceIn(0, count - 1)
        order = (1 until count).toMutableList().apply { add(defaultSlot, 0) }
        startX = x
        selected = 0
        pull = 0f
        visible = true
    }

    fun move(x: Float) {
        val cell = defaultSlot + 0.5f + (x - startX) / itemWidth
        val position = floor(cell).toInt().coerceIn(0, order.lastIndex)
        selected = order[position]
        pull = if (cell < 0f || cell > order.size) 0f else cell - position - 0.5f
    }

    fun close() {
        visible = false
        pull = 0f
    }
}

@Composable
internal fun rememberKeyMenuState(): KeyMenuState {
    val windowWidth = LocalWindowInfo.current.containerSize.width
    val density = LocalDensity.current
    return remember(windowWidth, density) {
        with(density) { KeyMenuState(windowWidth.toFloat(), ItemSize.toPx(), ContainerPadding.toPx()) }
    }
}

internal fun Modifier.trackLongPress(
    state: KeyMenuState,
    onPress: (Boolean) -> Unit,
    onTap: () -> Unit,
    items: () -> List<PopupItem>,
) = pointerInput(state) {
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        onPress(true)
        val deadline = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
        var open = false
        var x = down.position.x
        try {
            while (true) {
                val event = if (open) awaitPointerEvent() else {
                    withTimeoutOrNull((deadline - SystemClock.uptimeMillis()).coerceAtLeast(1L)) {
                        awaitPointerEvent()
                    }
                }
                if (event == null) {
                    open = true
                    state.open(x, items().size)
                    continue
                }
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) break
                change.consume()
                x = change.position.x
                if (open && change.position != change.previousPosition) state.move(x)
                if (!change.pressed) {
                    if (open) items().getOrNull(state.selected)?.onSelect?.invoke() else onTap()
                    break
                }
            }
        } finally {
            state.close()
            onPress(false)
        }
    }
}

@Composable
internal fun KeyPopupMenu(state: KeyMenuState, items: List<PopupItem>) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.visible) {
        if (state.visible) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    LaunchedEffect(state.selected) {
        if (state.visible) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = state.visible
    if (!visibility.currentState && !visibility.targetState) return

    val motion = MaterialTheme.motionScheme
    val spatial = motion.fastSpatialSpec<Float>()
    val effects = motion.fastEffectsSpec<Float>()
    val transition = rememberTransition(visibility, label = "KeyPopupMenu")
    val scale by transition.animateFloat({ spatial }, label = "scale") { if (it) 1f else 0.6f }
    val alpha by transition.animateFloat({ effects }, label = "alpha") { if (it) 1f else 0f }

    val density = LocalDensity.current
    val inset = with(density) { (ShadowPadding + ContainerPadding).toPx() }
    val offset = with(density) {
        IntOffset(
            (state.left - state.anchor.left - inset).roundToInt(),
            -(ItemSize + ContainerPadding * 2 + MenuGap + ShadowPadding * 2).roundToPx(),
        )
    }
    Popup(
        alignment = Alignment.TopStart,
        offset = offset,
        properties = PopupProperties(clippingEnabled = false),
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha.coerceIn(0f, 1f)
                    val origin = (state.anchor.center.x - state.left + inset) / size.width
                    transformOrigin = TransformOrigin(origin.coerceIn(0f, 1f), 1f)
                }
                .padding(ShadowPadding),
        ) {
            KeyMenuContainer(state, items)
        }
    }
}

@Composable
private fun KeyMenuContainer(state: KeyMenuState, items: List<PopupItem>) {
    val colors = KBoardTheme.colors
    val motion = MaterialTheme.motionScheme
    val order = state.order
    val target = order.indexOf(state.selected).coerceAtLeast(0) + state.pull * MagneticPull
    val indicator by animateFloatAsState(target, motion.fastSpatialSpec(), label = "indicator")
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.popup,
        contentColor = colors.popupContent,
        shadowElevation = 3.dp,
    ) {
        Box(Modifier.padding(ContainerPadding)) {
            Box(
                Modifier
                    .offset { IntOffset((indicator * ItemSize.toPx()).roundToInt(), 0) }
                    .size(ItemSize)
                    .background(colors.highlight, MaterialTheme.shapes.medium),
            )
            Row {
                order.forEach { index ->
                    val item = items[index]
                    val content by animateColorAsState(
                        if (index == state.selected) colors.highlightContent else colors.popupContent,
                        motion.fastEffectsSpec(),
                        label = "content",
                    )
                    Box(Modifier.size(ItemSize), contentAlignment = Alignment.Center) {
                        if (item.icon != null) Icon(item.icon, item.label, Modifier.size(24.dp), tint = content)
                        else Text(item.label, color = content, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}
