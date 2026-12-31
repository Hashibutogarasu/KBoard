package com.karasu256.kboard.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.karasu256.kboard.data.ThemeSettings
import com.karasu256.kboard.features.settings.appSettings

private fun darkColors() = darkColorScheme(
    primary = Color(0xFFFFB96A),
    surfaceContainer = Color(0xFF211F20),
    surfaceContainerHighest = Color(0xFF393738),
    onSurface = Color(0xFFE9E5E4),
    secondaryContainer = Color(0xFF57412E),
    onSecondaryContainer = Color(0xFFFFDFC4),
)

private fun lightColors() = lightColorScheme(
    primary = Color(0xFF865319),
    surfaceContainer = Color(0xFFF5EFEA),
    surfaceContainerHighest = Color.White,
    onSurface = Color(0xFF211F20),
    secondaryContainer = Color(0xFFFFDFC4),
    onSecondaryContainer = Color(0xFF422B19),
)

private fun Color.contentColor() = if (luminance() > 0.179f) Color.Black else Color.White

private fun Color.container(dark: Boolean) =
    if (dark) lerp(this, Color.Black, 0.55f) else lerp(this, Color.White, 0.65f)

private fun ColorScheme.customize(settings: ThemeSettings, dark: Boolean): ColorScheme {
    var scheme = this
    settings.primary?.let {
        val primary = Color(it)
        val container = primary.container(dark)
        scheme = scheme.copy(
            primary = primary,
            onPrimary = primary.contentColor(),
            primaryContainer = container,
            onPrimaryContainer = container.contentColor(),
            surfaceTint = primary,
        )
    }
    settings.secondary?.let {
        val secondary = Color(it)
        val container = secondary.container(dark)
        scheme = scheme.copy(
            secondary = secondary,
            onSecondary = secondary.contentColor(),
            secondaryContainer = container,
            onSecondaryContainer = container.contentColor(),
        )
    }
    return scheme
}

internal object KBoardTheme {
    val colors: KeyboardColors
        @Composable @ReadOnlyComposable get() = LocalKeyboardColors.current
}

@Composable
internal fun KBoardTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val settings = if (LocalInspectionMode.current) ThemeSettings() else context.appSettings.theme.saved
    val colors = remember(context, LocalConfiguration.current, dark, settings) {
        val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            if (dark) darkColors() else lightColors()
        }
        base.customize(settings, dark)
    }
    MaterialTheme(colorScheme = colors, motionScheme = MotionScheme.expressive()) {
        CompositionLocalProvider(LocalKeyboardColors provides colors.toKeyboardColors(), content = content)
    }
}
