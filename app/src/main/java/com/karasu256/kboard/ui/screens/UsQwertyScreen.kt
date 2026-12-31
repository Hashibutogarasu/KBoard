package com.karasu256.kboard.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.Key as DriverKey
import com.karasu256.kboard.ui.components.AlphanumericKey
import com.karasu256.kboard.ui.components.BackspaceKey
import com.karasu256.kboard.ui.components.CommaKey
import com.karasu256.kboard.ui.components.EnterKey
import com.karasu256.kboard.ui.components.LanguageKey
import com.karasu256.kboard.ui.components.LetterKey
import com.karasu256.kboard.ui.components.ModeKey
import com.karasu256.kboard.ui.components.PeriodKey
import com.karasu256.kboard.ui.components.ShiftKey
import com.karasu256.kboard.ui.components.ShiftState
import com.karasu256.kboard.ui.components.SpaceKey

private enum class UsPage { Letters, Numbers, Symbols }

@Composable
internal fun UsQwertyScreen(
    searching: Boolean,
    input: (DriverKey) -> Unit,
    openEmoji: () -> Unit,
    onChangeLayout: () -> Unit,
    onReturn: (() -> Unit)? = null,
    conversion: Boolean = false,
    onToggleConversion: () -> Unit = {},
) {
    var page by remember(onReturn != null) {
        mutableStateOf(if (onReturn != null) UsPage.Numbers else UsPage.Letters)
    }
    val rows = stringArrayResource(
        when (page) {
            UsPage.Letters -> R.array.us_qwerty_rows
            UsPage.Numbers -> R.array.us_number_rows
            UsPage.Symbols -> R.array.us_symbol_rows
        }
    )
    val numbersLabel = stringResource(R.string.numbers_label)
    val digits = stringResource(R.string.us_digits)
    val spacing = Arrangement.spacedBy(5.25.dp)
    val wideKey = 1.575f
    val doubleTapTimeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var shift by remember { mutableStateOf(ShiftState.Off) }
    var shiftedAt by remember { mutableStateOf(0L) }
    val onShift = {
        val now = SystemClock.uptimeMillis()
        shift = when {
            shift == ShiftState.Off -> ShiftState.Once
            shift == ShiftState.Once && now - shiftedAt <= doubleTapTimeout -> ShiftState.Locked
            else -> ShiftState.Off
        }
        shiftedAt = now
    }
    val type: (DriverKey) -> Unit = { key ->
        input(key)
        if (shift == ShiftState.Once) shift = ShiftState.Off
    }
    Column(Modifier.padding(start = 4.5.dp, end = 4.5.dp, bottom = 20.dp)) {
        rows.forEachIndexed { row, letters ->
            Row(Modifier.fillMaxWidth().height(45.dp), horizontalArrangement = spacing) {
                val inset = page == UsPage.Letters && row == 1
                if (inset) Spacer(Modifier.weight(0.425f))
                if (row == 2) {
                    when (page) {
                        UsPage.Letters -> ShiftKey(shift, wideKey, conversion, onToggleConversion, onShift)
                        UsPage.Numbers -> ModeKey(stringResource(R.string.symbols_label), wideKey) {
                            page = UsPage.Symbols
                        }
                        UsPage.Symbols -> ModeKey(numbersLabel, wideKey) { page = UsPage.Numbers }
                    }
                }
                letters.forEachIndexed { column, char ->
                    val lower = char.toString()
                    val upper = char.uppercaseChar().toString()
                    val letter = if (shift == ShiftState.Off) lower else upper
                    if (page != UsPage.Letters) {
                        LetterKey(lower, input)
                    } else if (row == 0) {
                        AlphanumericKey(
                            letter = letter,
                            alternate = if (shift == ShiftState.Off) upper else lower,
                            digit = digits[column].toString(),
                            input = type,
                        )
                    } else {
                        LetterKey(letter, type)
                    }
                }
                if (inset) Spacer(Modifier.weight(0.425f))
                if (row == 2) BackspaceKey(wideKey, input)
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth().height(46.dp), horizontalArrangement = spacing) {
            val letters = page == UsPage.Letters
            val modeLabel = when {
                letters -> numbersLabel
                onReturn != null -> stringResource(R.string.kana_keyboard)
                else -> stringResource(R.string.letters_label)
            }
            ModeKey(modeLabel, wideKey, pill = true) {
                when {
                    letters -> page = UsPage.Numbers
                    onReturn != null -> onReturn()
                    else -> page = UsPage.Letters
                }
            }
            if (page == UsPage.Symbols) LetterKey(stringResource(R.string.less_than), input, accent = true)
            else CommaKey(input, openEmoji)
            LanguageKey(onChangeLayout)
            SpaceKey(4.45f, input)
            if (page == UsPage.Symbols) LetterKey(stringResource(R.string.greater_than), input, accent = true)
            else PeriodKey(input)
            EnterKey(wideKey, searching, input)
        }
    }
}
