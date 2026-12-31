package com.karasu256.kboard.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.karasu256.kboard.R

@Composable
internal fun onOffText(enabled: Boolean): String =
    stringResource(if (enabled) R.string.on else R.string.off)

@Composable
internal fun englishConversionText(enabled: Boolean): String =
    stringResource(R.string.english_conversion_state, onOffText(enabled))
