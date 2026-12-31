package com.karasu256.kboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.ui.theme.KBoardTheme

internal enum class CategoryPage { Emoji, Symbols }

@Composable
internal fun RowScope.CategoryFooter(
    page: CategoryPage,
    keyboardLabel: String,
    onKeyboard: () -> Unit,
    onSelect: (CategoryPage) -> Unit,
    onKey: (Key) -> Unit,
) {
    val colors = KBoardTheme.colors
    Box(Modifier.weight(1.5f).fillMaxHeight().clickable(onClick = onKeyboard), contentAlignment = Alignment.Center) {
        Text(keyboardLabel, fontSize = 15.sp)
    }
    val active = page == CategoryPage.Emoji
    Icon(
        Icons.Outlined.EmojiEmotions,
        stringResource(R.string.emoji),
        Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
            .background(if (active) colors.highlight else colors.chip)
            .clickable { onSelect(CategoryPage.Emoji) }
            .padding(9.dp),
        tint = if (active) colors.highlightContent else colors.content,
    )
    val button = Modifier.weight(1f).fillMaxHeight().background(colors.chip, RoundedCornerShape(12.dp))
    val muted = colors.mutedContent
    Icon(Icons.Rounded.Gif, stringResource(R.string.gif), button.padding(5.dp), tint = muted)
    Icon(Icons.Outlined.StickyNote2, stringResource(R.string.stickers), button.padding(8.dp), tint = muted)
    Box(button, contentAlignment = Alignment.Center) { Text(stringResource(R.string.emoticons), fontSize = 18.sp) }
    val starred = page == CategoryPage.Symbols
    Icon(
        Icons.Outlined.StarOutline,
        stringResource(R.string.symbols),
        Modifier.weight(1f).fillMaxHeight().clip(if (starred) CircleShape else RoundedCornerShape(12.dp))
            .background(if (starred) colors.highlight else colors.chip)
            .clickable { onSelect(CategoryPage.Symbols) }
            .padding(8.dp),
        tint = if (starred) colors.highlightContent else colors.content,
    )
    KeyboardKey(
        weight = 1.3f,
        background = colors.emojiBackground,
        onSwipeLeft = { onKey(Key.DeleteWord) },
        onRelease = { onKey(Key.Backspace) },
    ) {
        Icon(Icons.AutoMirrored.Outlined.Backspace, stringResource(R.string.backspace), Modifier.size(26.dp))
    }
}
