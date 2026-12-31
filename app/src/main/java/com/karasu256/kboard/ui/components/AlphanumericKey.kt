package com.karasu256.kboard.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.data.Key as DriverKey
import com.karasu256.kboard.ui.theme.KBoardTheme

@Composable
internal fun RowScope.AlphanumericKey(
    letter: String,
    alternate: String,
    digit: String,
    input: (DriverKey) -> Unit,
) {
    KeyboardKey(
        onRelease = { input(DriverKey.Text(letter)) },
        menu = listOf(digit, alternate).map { value ->
            PopupItem(value) { input(DriverKey.Text(value)) }
        },
    ) {
        Text(letter, fontSize = 22.sp)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
            Text(
                digit,
                modifier = Modifier.padding(top = 1.dp, end = 2.dp),
                color = KBoardTheme.colors.keyHint,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp,
                lineHeight = 12.sp,
            )
        }
    }
}
