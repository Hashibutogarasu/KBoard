package com.karasu256.kboard.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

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

@Composable
internal fun KBoardTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val colors = remember(context, LocalConfiguration.current, dark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            if (dark) darkColors() else lightColors()
        }
    }
    MaterialTheme(colorScheme = colors, content = content)
}
