package com.karasu256.kboard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.R
import com.karasu256.kboard.ui.components.KeyboardKey

@Composable
internal fun UsQwertyScreen(onChangeLayout: () -> Unit) {
    val rows = stringArrayResource(R.array.us_qwerty_rows)
    val digits = stringResource(R.string.us_digits)
    val spacing = Arrangement.spacedBy(5.25.dp)
    val wideKey = 1.575f
    Column(Modifier.padding(start = 4.5.dp, end = 4.5.dp, bottom = 20.dp)) {
        rows.forEachIndexed { row, letters ->
            Row(Modifier.fillMaxWidth().height(45.dp), horizontalArrangement = spacing) {
                if (row == 1) Spacer(Modifier.weight(0.425f))
                if (row == 2) {
                    KeyboardKey(accent = true, weight = wideKey) {
                        Icon(painterResource(R.drawable.ic_shift), stringResource(R.string.shift))
                    }
                }
                letters.forEachIndexed { column, letter ->
                    KeyboardKey {
                        Text(letter.toString(), fontSize = 22.sp)
                        if (row == 0) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                                Text(
                                    digits[column].toString(),
                                    modifier = Modifier.padding(top = 1.dp, end = 2.dp),
                                    color = LocalContentColor.current.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp,
                                    lineHeight = 12.sp,
                                )
                            }
                        }
                    }
                }
                if (row == 1) Spacer(Modifier.weight(0.425f))
                if (row == 2) {
                    KeyboardKey(accent = true, weight = wideKey) {
                        Icon(Icons.AutoMirrored.Outlined.Backspace, stringResource(R.string.backspace))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth().height(46.dp), horizontalArrangement = spacing) {
            KeyboardKey(accent = true, pill = true, weight = wideKey) {
                Text(stringResource(R.string.numbers_label), fontSize = 14.sp, maxLines = 1)
            }
            KeyboardKey(accent = true) {
                Icon(
                    Icons.Outlined.EmojiEmotions,
                    stringResource(R.string.emoji),
                    Modifier.offset(y = (-9).dp).size(13.dp),
                )
                Text(stringResource(R.string.comma), Modifier.offset(y = 5.dp), fontSize = 18.sp)
            }
            KeyboardKey(onRelease = onChangeLayout) {
                Icon(Icons.Outlined.Language, stringResource(R.string.language), Modifier.size(20.dp))
            }
            KeyboardKey(weight = 4.45f) {
                Text(stringResource(R.string.english), fontSize = 11.sp)
            }
            KeyboardKey(accent = true) {
                Text(stringResource(R.string.period), Modifier.offset(y = 5.dp), fontSize = 18.sp)
            }
            KeyboardKey(accent = true, pill = true, weight = wideKey) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardReturn, stringResource(R.string.enter))
            }
        }
    }
}
