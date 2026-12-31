package com.karasu256.kboard.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.karasu256.kboard.R
import com.karasu256.kboard.features.licenses.loadLibraries
import com.mikepenz.markdown.m3.Markdown

@Composable
internal fun LicenseScreen(libraryId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val library = remember(context, libraryId) { loadLibraries(context).firstOrNull { it.uniqueId == libraryId } }
    SettingsScreen(R.string.open_source_licenses, onBack) {
        if (library == null) return@SettingsScreen
        item { Text(library.name, style = MaterialTheme.typography.headlineSmall) }
        library.licenses.forEach { license ->
            item { Text(license.name, style = MaterialTheme.typography.titleMedium) }
            license.licenseContent?.let { content ->
                item { Markdown(content.lineSequence().joinToString("\n") { it.trimStart() }) }
            }
        }
    }
}
