package com.karasu256.kboard

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.driver.Key as DriverKey
import com.karasu256.kboard.driver.Suggestion
import com.karasu256.kboard.emoji.EmojiCatalog
import com.karasu256.kboard.emoji.RecentEmoji
import com.karasu256.kboard.twemoji.R as TwemojiR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val twemoji = FontFamily(Font(TwemojiR.font.twemoji))

private enum class Page { Kana, Emoji, Search }

@Composable
internal fun Keyboard(
    composing: Boolean = false,
    suggestions: List<Suggestion> = emptyList(),
    recent: RecentEmoji = RecentEmoji(),
    onKey: (DriverKey) -> Unit = {},
    onSelect: (Suggestion) -> Unit = {},
    onSwitch: () -> Unit = {},
) {
    var page by remember { mutableStateOf(Page.Kana) }
    var query by remember { mutableStateOf("") }
    val assets = LocalContext.current.assets
    val catalog by produceState<EmojiCatalog?>(null, assets) {
        value = withContext(Dispatchers.IO) {
            assets.open("twemoji/emoji.tsv").bufferedReader().useLines { EmojiCatalog(it) }
        }
    }
    val searching = page == Page.Search
    val openEmoji = { page = Page.Emoji }
    val input: (DriverKey) -> Unit = if (!searching) onKey else { key ->
        when (key) {
            is DriverKey.Text -> query += key.value
            DriverKey.Backspace -> query = query.dropLast(1)
            DriverKey.DeleteWord -> query = ""
            DriverKey.Space -> query += ' '
            DriverKey.Enter -> page = Page.Emoji
            else -> Unit
        }
    }
    val kana = stringArrayResource(R.array.kana_flick_labels)
    val keySpacing = Arrangement.spacedBy(4.5.dp)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            color = if (page == Page.Emoji) MaterialTheme.colorScheme.surfaceContainerLow
            else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            if (page == Page.Emoji) {
                EmojiKeyboard(
                    catalog = catalog,
                    recent = recent,
                    query = query,
                    onSearch = { page = Page.Search },
                    onBack = {
                        if (query.isEmpty()) page = Page.Kana else query = ""
                    },
                    onKana = {
                        query = ""
                        page = Page.Kana
                    },
                    onKey = onKey,
                )
                return@Surface
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
                    .padding(start = 4.dp, end = 4.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(5.75.dp),
            ) {
                if (searching) {
                    EmojiSearch(catalog, recent, query, onBack = {
                        query = ""
                        page = Page.Emoji
                    }, onKey = onKey)
                }
                Toolbar(if (searching) emptyList() else suggestions, onSelect, openEmoji, searching)
                repeat(4) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(51.5.dp),
                        horizontalArrangement = keySpacing,
                    ) {
                        when (row) {
                            0 -> Key(accent = true, hold = true, onRelease = { input(DriverKey.Undo) }) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.undo))
                            }
                            1 -> Key(accent = true, onRelease = { input(DriverKey.Left) }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowLeft, stringResource(R.string.left))
                            }
                            2 -> Row(Modifier.weight(1f), horizontalArrangement = keySpacing) {
                                Key(accent = true) {
                                    Text(stringResource(R.string.numbers_label), fontSize = 14.sp, maxLines = 1)
                                }
                                Key(accent = true, onRelease = openEmoji) {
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
                                Key(flickLabels = labels, onText = input) { Text(labels.take(1), fontSize = 19.sp) }
                            }
                        } else {
                            if (composing && !searching) {
                                Key(onRelease = { onKey(DriverKey.ModifyKana) }) {
                                    Text(stringResource(R.string.modify_kana), fontSize = 16.sp)
                                }
                            } else {
                                Key(onRelease = onSwitch) { Icon(Icons.Outlined.Language, stringResource(R.string.language)) }
                            }
                            Key(flickLabels = kana.last(), onText = input) { Text(kana.last().take(1), fontSize = 19.sp) }
                            Key(flickLabels = stringResource(R.string.punctuation_flick_labels), onText = input) {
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
                        Key(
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
    }
}

@Composable
private fun Toolbar(
    suggestions: List<Suggestion>,
    onSelect: (Suggestion) -> Unit,
    onEmoji: () -> Unit,
    searching: Boolean,
) {
    val toolbar = Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 2.dp).height(44.dp)
    if (suggestions.isNotEmpty()) {
        LazyRow(modifier = toolbar, verticalAlignment = Alignment.CenterVertically) {
            items(suggestions) { suggestion ->
                Box(
                    Modifier.fillMaxHeight().clickable { onSelect(suggestion) }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(suggestion.text, fontFamily = twemoji, maxLines = 1)
                }
            }
        }
        return
    }
    Row(
        modifier = toolbar,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = Modifier.size(34.dp).padding(7.dp)
        Icon(Icons.Rounded.Window, stringResource(R.string.menu), icon)
        val emojiButton = if (searching) {
            Modifier.size(58.dp, 26.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                .padding(vertical = 3.dp)
        } else icon
        Icon(
            Icons.Outlined.EmojiEmotions,
            stringResource(R.string.emoji),
            Modifier.clickable(onClick = onEmoji).then(emojiButton),
            tint = if (searching) MaterialTheme.colorScheme.onPrimaryContainer else LocalContentColor.current,
        )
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
internal fun RowScope.Key(
    accent: Boolean = false,
    pill: Boolean = false,
    weight: Float = 1f,
    background: Color? = null,
    flickLabels: String? = null,
    onText: ((DriverKey.Text) -> Unit)? = null,
    hold: Boolean = false,
    onSwipeLeft: (() -> Unit)? = null,
    onRelease: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var direction by remember { mutableStateOf<FlickDirection?>(null) }
    val release by rememberUpdatedState<(FlickDirection) -> Unit> { selected ->
        if (selected == FlickDirection.Left && onSwipeLeft != null) {
            onSwipeLeft()
        } else if (flickLabels != null) {
            onText?.invoke(DriverKey.Text(flickLabels[selected.ordinal].toString()))
        } else onRelease?.invoke()
    }
    Surface(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .trackFlick(flickLabels != null, onSwipeLeft != null, hold, { release(it) }) { direction = it }
            .semantics {
                if (onText != null || onRelease != null) {
                    onClick {
                        release(FlickDirection.Center)
                        true
                    }
                }
            },
        shape = if (pill) CircleShape else RoundedCornerShape(7.dp),
        color = background ?: if (accent) colors.secondaryContainer else colors.surfaceContainerHighest,
        contentColor = if (accent) colors.onSecondaryContainer else colors.onSurface,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().keyHighlight(
                if (onSwipeLeft != null && direction != null) FlickDirection.Center else direction,
                colors.onSurface, colors.primary,
            ),
            contentAlignment = Alignment.Center,
        ) {
            content()
            if (flickLabels != null) {
                direction?.let { FlickPreview(flickLabels, it) }
            } else if (onSwipeLeft != null && direction == FlickDirection.Left) {
                val offset = with(LocalDensity.current) { 40.dp.roundToPx() }
                Popup(Alignment.TopCenter, IntOffset(0, -offset)) {
                    Surface(
                        modifier = Modifier.size(56.dp, 40.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.erase), fontSize = 14.sp)
                        }
                    }
                }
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
