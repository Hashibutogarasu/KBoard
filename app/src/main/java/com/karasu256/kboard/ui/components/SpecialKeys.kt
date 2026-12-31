package com.karasu256.kboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.Key as DriverKey
import com.karasu256.kboard.ui.theme.KBoardTheme
import com.karasu256.kboard.ui.util.englishConversionText

internal enum class ShiftState { Off, Once, Locked }

@Composable
internal fun RowScope.ShiftKey(
    state: ShiftState,
    weight: Float,
    conversion: Boolean,
    onToggleConversion: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = KBoardTheme.colors
    val description = englishConversionText(conversion)
    KeyboardKey(
        accent = true,
        weight = weight,
        background = when (state) {
            ShiftState.Off -> null
            ShiftState.Once -> colors.highlightContainer
            ShiftState.Locked -> colors.highlight
        },
        onRelease = onClick,
        onLongPress = onToggleConversion,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
            Box(
                Modifier.padding(5.dp).size(5.dp).semantics { stateDescription = description }.background(
                    when {
                        !conversion -> colors.mutedContent
                        state == ShiftState.Locked -> colors.highlightContent
                        else -> colors.highlight
                    },
                    CircleShape,
                )
            )
        }
        Icon(
            painterResource(R.drawable.ic_shift),
            stringResource(R.string.shift),
            tint = when (state) {
                ShiftState.Off -> LocalContentColor.current
                ShiftState.Once -> colors.highlightContainerContent
                ShiftState.Locked -> colors.highlightContent
            },
        )
    }
}

@Composable
internal fun RowScope.ModeKey(label: String, weight: Float, pill: Boolean = false, onClick: () -> Unit) {
    KeyboardKey(accent = true, pill = pill, weight = weight, onRelease = onClick) {
        Text(label, fontSize = 14.sp, maxLines = 1)
    }
}

@Composable
internal fun RowScope.BackspaceKey(weight: Float, input: (DriverKey) -> Unit) {
    KeyboardKey(
        accent = true,
        weight = weight,
        onSwipeLeft = { input(DriverKey.DeleteWord) },
        onRelease = { input(DriverKey.Backspace) },
    ) {
        Icon(Icons.AutoMirrored.Outlined.Backspace, stringResource(R.string.backspace))
    }
}

@Composable
internal fun RowScope.CommaKey(input: (DriverKey) -> Unit, openEmoji: () -> Unit) {
    val comma = stringResource(R.string.comma)
    KeyboardKey(
        accent = true,
        onRelease = { input(DriverKey.Text(comma)) },
        menu = listOf(
            PopupItem(stringResource(R.string.emoji), Icons.Outlined.EmojiEmotions, openEmoji),
            PopupItem(comma) { input(DriverKey.Text(comma)) },
        ),
    ) {
        Icon(
            Icons.Outlined.EmojiEmotions,
            stringResource(R.string.emoji),
            Modifier.offset(y = (-9).dp).size(13.dp),
        )
        Text(comma, Modifier.offset(y = 5.dp), fontSize = 18.sp)
    }
}

@Composable
internal fun RowScope.PeriodKey(input: (DriverKey) -> Unit) {
    val period = stringResource(R.string.period)
    KeyboardKey(
        accent = true,
        onRelease = { input(DriverKey.Text(period)) },
        menu = stringResource(R.string.us_period_menu).map { symbol ->
            PopupItem(symbol.toString()) { input(DriverKey.Text(symbol.toString())) }
        },
    ) {
        Text(period, Modifier.offset(y = 5.dp), fontSize = 18.sp)
    }
}

@Composable
internal fun RowScope.SpaceKey(weight: Float, input: (DriverKey) -> Unit) {
    KeyboardKey(weight = weight, onRelease = { input(DriverKey.Space) }) {
        Text(stringResource(R.string.english), fontSize = 11.sp)
    }
}

@Composable
internal fun RowScope.EnterKey(weight: Float, searching: Boolean, input: (DriverKey) -> Unit) {
    KeyboardKey(accent = true, pill = true, weight = weight, onRelease = { input(DriverKey.Enter) }) {
        if (searching) Icon(Icons.Rounded.Search, stringResource(R.string.search))
        else Icon(Icons.AutoMirrored.Rounded.KeyboardReturn, stringResource(R.string.enter))
    }
}
