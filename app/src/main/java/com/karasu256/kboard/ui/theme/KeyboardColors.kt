package com.karasu256.kboard.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal data class KeyboardColors(
    val background: Color,
    val emojiBackground: Color,
    val content: Color,
    val contentVariant: Color,
    val inactiveContent: Color,
    val mutedContent: Color,
    val scrollbar: Color,
    val pressedOverlay: Color,
    val key: Color,
    val keyContent: Color,
    val keyHint: Color,
    val accentKey: Color,
    val accentKeyContent: Color,
    val accentKeyHint: Color,
    val highlight: Color,
    val highlightContent: Color,
    val highlightContainer: Color,
    val highlightContainerContent: Color,
    val popup: Color,
    val popupContent: Color,
    val chip: Color,
    val searchField: Color,
    val delete: Color,
    val deleteContent: Color,
)

internal fun ColorScheme.toKeyboardColors() = KeyboardColors(
    background = surfaceContainer,
    emojiBackground = surfaceContainerLow,
    content = onSurface,
    contentVariant = onSurfaceVariant,
    inactiveContent = onSurface.copy(alpha = 0.62f),
    mutedContent = onSurface.copy(alpha = 0.28f),
    scrollbar = onSurface.copy(alpha = 0.4f),
    pressedOverlay = onSurface.copy(alpha = 0.1f),
    key = surfaceContainerHighest,
    keyContent = onSurface,
    keyHint = onSurface.copy(alpha = 0.8f),
    accentKey = secondaryContainer,
    accentKeyContent = onSecondaryContainer,
    accentKeyHint = onSecondaryContainer.copy(alpha = 0.4f),
    highlight = primary,
    highlightContent = onPrimary,
    highlightContainer = primaryContainer,
    highlightContainerContent = onPrimaryContainer,
    popup = surfaceContainerHighest,
    popupContent = onSurface,
    chip = surfaceContainerHigh,
    searchField = surfaceVariant,
    delete = errorContainer,
    deleteContent = onErrorContainer,
)

internal val LocalKeyboardColors = staticCompositionLocalOf<KeyboardColors> {
    error("KBoardTheme is not applied")
}
