package com.karasu256.kboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.RecentEmoji
import com.karasu256.kboard.features.emoji.EmojiCatalog
import com.karasu256.kboard.ui.theme.KBoardTheme

@Composable
internal fun EmojiSearch(
    catalog: EmojiCatalog?,
    recent: RecentEmoji,
    query: String,
    onBack: () -> Unit,
    onKey: (Key) -> Unit,
) {
    val paint = rememberEmojiPaint()
    val entries = remember(catalog, recent, query) {
        if (catalog == null) emptyList()
        else if (query.isBlank()) catalog.recent(recent).ifEmpty { catalog.groups[1].orEmpty() }
        else catalog.search(query)
    }
    val colors = KBoardTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(stringResource(R.string.emoji_search), Modifier.padding(start = 10.dp))
        }
        Column(Modifier.clip(RoundedCornerShape(16.dp)).background(colors.key)) {
            LazyHorizontalGrid(GridCells.Fixed(2), Modifier.height(104.dp)) {
                items(entries) { entry ->
                    EmojiCell(entry, paint, Modifier.width(46.dp)) { onKey(Key.Emoji(it)) }
                }
            }
            Row(Modifier.fillMaxWidth().height(36.dp).background(colors.searchField).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, null, Modifier.size(18.dp))
                Text(query.ifEmpty { stringResource(R.string.search) }, Modifier.padding(start = 12.dp), maxLines = 1)
            }
        }
    }
}
