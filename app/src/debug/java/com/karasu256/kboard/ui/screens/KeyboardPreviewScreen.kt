package com.karasu256.kboard.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R

@Composable
internal fun KeyboardPreviewScreen() {
    val focusRequester = remember { FocusRequester() }
    Surface(Modifier.fillMaxSize()) {
        OutlinedTextField(
            state = rememberTextFieldState(),
            label = { Text(stringResource(R.string.input_text)) },
            modifier = Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .focusRequester(focusRequester),
        )
    }
    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }
}
