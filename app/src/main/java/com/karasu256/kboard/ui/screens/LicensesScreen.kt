package com.karasu256.kboard.ui.screens

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R
import com.karasu256.kboard.features.licenses.loadLibraries

@Composable
internal fun LicensesScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val libraries = remember(context) { loadLibraries(context) }
    SettingsScreen(R.string.open_source_licenses, onBack, spacing = 2.dp) {
        itemsIndexed(libraries, key = { _, library -> library.uniqueId }) { index, library ->
            val outer = MaterialTheme.shapes.large
            val inner = CornerSize(4.dp)
            val top = if (index == 0) outer.topStart else inner
            val bottom = if (index == libraries.lastIndex) outer.bottomStart else inner
            SettingsRow(
                SettingsItem(
                    icon = null,
                    label = library.name,
                    onClick = { onOpen(library.uniqueId) },
                    description = library.licenses.firstOrNull()?.name,
                ),
                shape = outer.copy(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom),
            )
        }
    }
}
