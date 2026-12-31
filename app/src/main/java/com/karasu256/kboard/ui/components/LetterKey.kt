package com.karasu256.kboard.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.data.Key as DriverKey

@Composable
internal fun RowScope.LetterKey(letter: String, input: (DriverKey) -> Unit, accent: Boolean = false) {
    KeyboardKey(accent = accent, onRelease = { input(DriverKey.Text(letter)) }) {
        Text(letter, fontSize = 22.sp)
    }
}
