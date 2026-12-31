package com.karasu256.kboard.ui.components

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlin.math.abs

internal enum class FlickDirection(val x: Int, val y: Int) {
    Center(0, 0), Left(-1, 0), Up(0, -1), Right(1, 0), Down(0, 1)
}

private fun Offset.direction(threshold: Float): FlickDirection = when {
    getDistance() <= threshold -> FlickDirection.Center
    abs(x) > abs(y) -> if (x < 0) FlickDirection.Left else FlickDirection.Right
    else -> if (y < 0) FlickDirection.Up else FlickDirection.Down
}

internal fun Modifier.trackFlick(
    hasGuide: Boolean,
    backspace: Boolean,
    hold: Boolean,
    onRelease: (FlickDirection) -> Unit,
    onChange: (FlickDirection?) -> Unit,
) = pointerInput(hasGuide, backspace, hold) {
    val threshold = 16.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        onChange(FlickDirection.Center)
        var deadline = if (hold || backspace) down.uptimeMillis + viewConfiguration.longPressTimeoutMillis else null
        var held = false
        var swiped = false
        try {
            while (true) {
                val timeout = deadline
                val event = if (timeout == null) awaitPointerEvent() else {
                    withTimeoutOrNull((timeout - SystemClock.uptimeMillis()).coerceAtLeast(1L)) {
                        awaitPointerEvent()
                    }
                }
                if (event == null) {
                    held = true
                    onRelease(FlickDirection.Center)
                    deadline = if (backspace) SystemClock.uptimeMillis() + 65L else null
                    continue
                }
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) break
                change.consume()
                val delta = change.position - down.position
                val direction = when {
                    hasGuide -> delta.direction(threshold)
                    backspace && !held && delta.direction(threshold) == FlickDirection.Left -> {
                        swiped = true
                        deadline = null
                        FlickDirection.Left
                    }
                    else -> FlickDirection.Center
                }
                if (!change.pressed) {
                    if (!held && (!swiped || direction == FlickDirection.Left)) onRelease(direction)
                    break
                }
                onChange(direction)
            }
        } finally {
            onChange(null)
        }
    }
}

internal fun Modifier.keyHighlight(
    direction: FlickDirection?,
    foreground: Color,
    highlight: Color,
) = drawBehind {
    if (direction == null) return@drawBehind
    drawRect(foreground, alpha = 0.1f)
    val triangle = Path()
    triangle.moveTo(center.x, center.y)
    when (direction) {
        FlickDirection.Center -> return@drawBehind
        FlickDirection.Left -> {
            triangle.lineTo(0f, 0f)
            triangle.lineTo(0f, size.height)
        }
        FlickDirection.Up -> {
            triangle.lineTo(0f, 0f)
            triangle.lineTo(size.width, 0f)
        }
        FlickDirection.Right -> {
            triangle.lineTo(size.width, 0f)
            triangle.lineTo(size.width, size.height)
        }
        FlickDirection.Down -> {
            triangle.lineTo(0f, size.height)
            triangle.lineTo(size.width, size.height)
        }
    }
    triangle.close()
    drawPath(triangle, highlight)
}

@Composable
internal fun FlickPreview(labels: String, direction: FlickDirection) {
    val gap = if (direction == FlickDirection.Up) 48.dp else 5.75.dp
    val diameter = 58.dp
    val shadowPadding = 8.dp
    val offset = with(LocalDensity.current) { (diameter + gap + shadowPadding).roundToPx() }
    Popup(
        alignment = Alignment.TopCenter,
        offset = IntOffset(0, -offset),
        properties = PopupProperties(clippingEnabled = false),
    ) {
        Surface(
            modifier = Modifier.padding(shadowPadding).size(diameter),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 6.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (direction == FlickDirection.Center) {
                    FlickDirection.entries.forEach { item ->
                        val size = if (item == FlickDirection.Center) 23.sp else 13.sp
                        Text(
                            text = labels[item.ordinal].toString(),
                            modifier = Modifier.offset(20.5.dp * item.x, 20.5.dp * item.y),
                            fontSize = size,
                            lineHeight = size,
                        )
                    }
                } else {
                    Text(labels[direction.ordinal].toString(), fontSize = 26.sp, lineHeight = 26.sp)
                }
            }
        }
    }
}
