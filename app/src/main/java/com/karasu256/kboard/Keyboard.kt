package com.karasu256.kboard

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.ArrowLeft
import androidx.compose.material.icons.automirrored.rounded.ArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun Keyboard() {
    val kana = stringArrayResource(R.array.kana_flick_labels)
    val keySpacing = Arrangement.spacedBy(4.5.dp)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
                    .padding(start = 4.dp, end = 4.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(5.75.dp),
            ) {
                Toolbar()
                repeat(4) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(51.5.dp),
                        horizontalArrangement = keySpacing,
                    ) {
                        when (row) {
                            0 -> Key(accent = true) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.undo))
                            }
                            1 -> Key(accent = true) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowLeft, stringResource(R.string.left))
                            }
                            2 -> Row(Modifier.weight(1f), horizontalArrangement = keySpacing) {
                                Key(accent = true) {
                                    Text(stringResource(R.string.numbers_label), fontSize = 14.sp, maxLines = 1)
                                }
                                Key(accent = true) {
                                    Icon(Icons.Outlined.EmojiEmotions, stringResource(R.string.emoji), Modifier.size(20.dp))
                                }
                            }
                            3 -> Key(accent = true, pill = true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.kana_label), fontSize = 18.sp)
                                    Text(
                                        stringResource(R.string.latin_label),
                                        color = LocalContentColor.current.copy(alpha = 0.4f),
                                        fontSize = 26.sp,
                                    )
                                }
                            }
                        }

                        if (row < 3) {
                            repeat(3) { column ->
                                val labels = kana[row * 3 + column]
                                Key(flickLabels = labels) { Text(labels.take(1), fontSize = 19.sp) }
                            }
                        } else {
                            Key { Icon(Icons.Outlined.Language, stringResource(R.string.language)) }
                            Key(flickLabels = kana.last()) { Text(kana.last().take(1), fontSize = 19.sp) }
                            Key(flickLabels = stringResource(R.string.punctuation_flick_labels)) {
                                Text(
                                    stringResource(R.string.punctuation_label),
                                    textAlign = TextAlign.Center,
                                    fontSize = 12.sp,
                                    lineHeight = 12.sp,
                                )
                            }
                        }

                        Key(accent = true, pill = row == 3) {
                            when (row) {
                                0 -> Icon(Icons.AutoMirrored.Outlined.Backspace, stringResource(R.string.backspace))
                                1 -> Icon(Icons.AutoMirrored.Rounded.ArrowRight, stringResource(R.string.right))
                                2 -> Icon(Icons.Rounded.SpaceBar, stringResource(R.string.space))
                                3 -> Icon(Icons.AutoMirrored.Rounded.KeyboardReturn, stringResource(R.string.enter))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Toolbar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, bottom = 2.dp)
            .height(44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = Modifier.size(34.dp).padding(7.dp)
        Icon(Icons.Rounded.Window, stringResource(R.string.menu), icon)
        Icon(Icons.Outlined.EmojiEmotions, stringResource(R.string.emoji), icon)
        Icon(Icons.Rounded.ContentPaste, stringResource(R.string.clipboard), icon)
        Icon(Icons.Rounded.Settings, stringResource(R.string.settings), icon)
        Icon(
            Icons.Rounded.Mic,
            stringResource(R.string.microphone),
            Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape).then(icon),
        )
    }
}

@Composable
private fun RowScope.Key(
    accent: Boolean = false,
    pill: Boolean = false,
    flickLabels: String? = null,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var direction by remember { mutableStateOf<FlickDirection?>(null) }
    Surface(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .trackFlick(flickLabels != null) { direction = it },
        shape = if (pill) CircleShape else RoundedCornerShape(7.dp),
        color = if (accent) colors.secondaryContainer else colors.surfaceContainerHighest,
        contentColor = if (accent) colors.onSecondaryContainer else colors.onSurface,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().keyHighlight(direction, colors.onSurface, colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            content()
            if (flickLabels != null) {
                direction?.let { FlickPreview(flickLabels, it) }
            }
        }
    }
}

@Preview(widthDp = 411, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(widthDp = 411, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun KeyboardPreview() {
    KBoardTheme { Keyboard() }
}
