package com.karasu256.kboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.Suggestion
import com.karasu256.kboard.ui.theme.KBoardTheme
import com.karasu256.kboard.ui.theme.KeyboardFonts.twemoji

@Composable
internal fun KeyboardToolbar(
    suggestions: List<Suggestion>,
    onSelect: (Suggestion) -> Unit,
    onEmoji: () -> Unit,
    searching: Boolean,
    onClipboard: () -> Unit,
    onSettings: () -> Unit,
) {
    val toolbar = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, bottom = 2.dp).height(44.dp)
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
            Modifier.size(58.dp, 26.dp).background(KBoardTheme.colors.highlightContainer, CircleShape)
                .padding(vertical = 3.dp)
        } else icon
        Icon(
            Icons.Outlined.EmojiEmotions,
            stringResource(R.string.emoji),
            Modifier.clickable(onClick = onEmoji).then(emojiButton),
            tint = if (searching) KBoardTheme.colors.highlightContainerContent else LocalContentColor.current,
        )
        Icon(
            Icons.Rounded.ContentPaste,
            stringResource(R.string.clipboard),
            Modifier.clip(CircleShape).clickable(onClick = onClipboard).then(icon),
        )
        Icon(
            Icons.Rounded.Settings,
            stringResource(R.string.settings),
            Modifier.clip(CircleShape).clickable(onClick = onSettings).then(icon),
        )
        Icon(
            Icons.Rounded.Mic,
            stringResource(R.string.microphone),
            Modifier.background(KBoardTheme.colors.key, CircleShape).then(icon),
        )
    }
}
