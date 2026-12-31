package com.karasu256.kboard.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R

@Composable
internal fun RowScope.LanguageKey(onChangeLayout: () -> Unit) {
    KeyboardKey(onRelease = onChangeLayout) {
        Icon(Icons.Outlined.Language, stringResource(R.string.language), Modifier.size(20.dp))
    }
}
