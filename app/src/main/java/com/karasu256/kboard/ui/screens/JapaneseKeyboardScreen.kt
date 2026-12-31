package com.karasu256.kboard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.ArrowLeft
import androidx.compose.material.icons.automirrored.rounded.ArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.Key as DriverKey
import com.karasu256.kboard.ui.components.KeyboardKey

@Composable
internal fun JapaneseKeyboardScreen(
    composing: Boolean,
    searching: Boolean,
    input: (DriverKey) -> Unit,
    openEmoji: () -> Unit,
    onChangeLayout: () -> Unit,
    onSwitch: () -> Unit,
) {
    val kana = stringArrayResource(R.array.kana_flick_labels)
    val keySpacing = Arrangement.spacedBy(4.5.dp)
    Column(
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(5.75.dp),
    ) {
        repeat(4) { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(51.5.dp),
                horizontalArrangement = keySpacing,
            ) {
                when (row) {
                    0 -> KeyboardKey(accent = true, hold = true, onRelease = { input(DriverKey.Undo) }) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.undo))
                    }
                    1 -> KeyboardKey(accent = true, onRelease = { input(DriverKey.Left) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowLeft, stringResource(R.string.left))
                    }
                    2 -> Row(Modifier.weight(1f), horizontalArrangement = keySpacing) {
                        KeyboardKey(accent = true) {
                            Text(stringResource(R.string.numbers_label), fontSize = 14.sp, maxLines = 1)
                        }
                        KeyboardKey(accent = true, onRelease = openEmoji) {
                            Icon(Icons.Outlined.EmojiEmotions, stringResource(R.string.emoji), Modifier.size(20.dp))
                        }
                    }
                    3 -> KeyboardKey(accent = true, pill = true, onRelease = onChangeLayout) {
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
                        KeyboardKey(flickLabels = labels, onText = input) { Text(labels.take(1), fontSize = 19.sp) }
                    }
                } else {
                    if (composing && !searching) {
                        KeyboardKey(onRelease = { input(DriverKey.ModifyKana) }) {
                            Text(stringResource(R.string.modify_kana), fontSize = 16.sp)
                        }
                    } else {
                        KeyboardKey(onRelease = onSwitch) { Icon(Icons.Outlined.Language, stringResource(R.string.language)) }
                    }
                    KeyboardKey(flickLabels = kana.last(), onText = input) { Text(kana.last().take(1), fontSize = 19.sp) }
                    KeyboardKey(flickLabels = stringResource(R.string.punctuation_flick_labels), onText = input) {
                        Text(
                            stringResource(R.string.punctuation_label),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            lineHeight = 12.sp,
                        )
                    }
                }

                val action = when (row) {
                    0 -> DriverKey.Backspace
                    1 -> DriverKey.Right
                    2 -> DriverKey.Space
                    else -> DriverKey.Enter
                }
                KeyboardKey(
                    accent = true,
                    pill = row == 3,
                    onSwipeLeft = if (row == 0) ({ input(DriverKey.DeleteWord) }) else null,
                    onRelease = { input(action) },
                ) {
                    when (row) {
                        0 -> Icon(Icons.AutoMirrored.Outlined.Backspace, stringResource(R.string.backspace))
                        1 -> Icon(Icons.AutoMirrored.Rounded.ArrowRight, stringResource(R.string.right))
                        2 -> if (composing && !searching) Text(stringResource(R.string.convert))
                        else Icon(Icons.Rounded.SpaceBar, stringResource(R.string.space))
                        3 -> if (searching) Icon(Icons.Rounded.Search, stringResource(R.string.search))
                        else Icon(Icons.AutoMirrored.Rounded.KeyboardReturn, stringResource(R.string.enter))
                    }
                }
            }
        }
    }
}
