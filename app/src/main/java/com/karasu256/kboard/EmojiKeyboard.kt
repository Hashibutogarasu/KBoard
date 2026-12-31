package com.karasu256.kboard

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.EmojiSupportMatch
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.driver.Key
import com.karasu256.kboard.emoji.Emoji
import com.karasu256.kboard.emoji.EmojiCatalog
import com.karasu256.kboard.emoji.RecentEmoji
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
private fun rememberEmojiPaint(): Paint {
    val typeface = LocalFontFamilyResolver.current.resolve(twemoji).value as Typeface
    val pixels = with(LocalDensity.current) { 34.sp.toPx() }
    return remember(typeface, pixels) {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
            textSize = pixels
        }
    }
}

@Composable
internal fun EmojiKeyboard(
    catalog: EmojiCatalog?,
    recent: RecentEmoji,
    query: String,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    onKana: () -> Unit,
    onKey: (Key) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val columns = 9
    val footerHeight = 45.dp
    val categories = remember {
        with(Icons.Rounded) {
            listOf(AccessTimeFilled, EmojiEmotions, EmojiPeople, EmojiNature, EmojiFoodBeverage,
                EmojiTransportation, EmojiEvents, EmojiObjects, EmojiSymbols, Flag)
        }
    }
    val titles = stringArrayResource(R.array.emoji_categories)
    val paint = rememberEmojiPaint()
    val rows = remember(catalog) {
        catalog?.groups?.mapValues { it.value.chunked(columns) }.orEmpty()
    }
    val groups = remember(catalog, recent, query) {
        if (catalog == null) emptyMap()
        else if (query.isNotBlank()) mapOf(0 to catalog.search(query).chunked(columns))
        else buildMap {
            val history = catalog.recent(recent)
            if (history.isNotEmpty()) put(0, history.chunked(columns))
            putAll(rows)
        }
    }
    val starts = remember(groups) {
        var index = 0
        groups.mapValues { (_, entries) -> index.also { index += entries.size + 1 } }
    }
    val grid = rememberLazyListState()
    val tabs = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val selected = remember(starts) {
        derivedStateOf { starts.keys.lastOrNull { starts.getValue(it) <= grid.firstVisibleItemIndex } ?: 0 }
    }
    LaunchedEffect(selected) {
        snapshotFlow { selected.value }.collectLatest { category ->
            val layout = tabs.layoutInfo
            if (category <= 1) tabs.animateScrollToItem(0)
            else if (layout.visibleItemsInfo.none {
                it.index == category + 1 && it.offset >= 0 && it.offset + it.size <= layout.viewportEndOffset
            }) {
                tabs.animateScrollToItem(category)
            }
        }
    }
    val footerOffset = remember { Animatable(0f) }
    LaunchedEffect(grid) {
        snapshotFlow { if (grid.isScrollInProgress) grid.lastScrolledForward else null }
            .collectLatest { forward ->
                if (forward == null) delay(300)
                footerOffset.animateTo(if (forward == true) 1f else 0f, tween(150))
            }
    }
    val onEmoji: (String) -> Unit = { onKey(Key.Emoji(it)) }
    val rowCount = remember(groups) {
        groups.values.sumOf { it.size + 1 }.coerceAtLeast(1)
    }
    Column(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
            .padding(bottom = 14.dp)
            .height(275.dp),
    ) {
        Row(Modifier.height(44.dp).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            LazyRow(
                state = tabs,
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(end = 14.dp),
            ) {
                item {
                    Row(
                        Modifier.padding(horizontal = 8.dp).width(110.dp).height(34.dp)
                            .clip(CircleShape).background(colors.surfaceContainerHigh)
                            .clickable(onClick = onSearch).padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Search, null, Modifier.size(18.dp))
                        Text(query.ifEmpty { stringResource(R.string.search) }, fontSize = 13.sp, maxLines = 1)
                    }
                }
                items(categories.size) { index ->
                    val active = index == selected.value && query.isBlank()
                    Box(
                        Modifier.padding(end = 1.5.dp).size(34.dp).clip(CircleShape)
                            .background(if (active) colors.primary else colors.surfaceContainerLow)
                            .clickable(enabled = index in starts && query.isBlank()) {
                                scope.launch { grid.animateScrollToItem(starts.getValue(index)) }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            categories[index], titles[index], Modifier.size(18.dp),
                            tint = if (active) colors.onPrimary else colors.onSurface.copy(alpha = 0.62f),
                        )
                    }
                }
            }
        }
        Box(Modifier.weight(1f).clipToBounds()) {
            LazyColumn(
                state = grid,
                contentPadding = PaddingValues(start = 5.dp, end = 5.dp, bottom = footerHeight),
                modifier = Modifier.fillMaxSize(),
            ) {
                groups.forEach { (index, section) ->
                    item(key = index, contentType = "header") {
                        Box(Modifier.height(24.dp).padding(start = 7.dp), contentAlignment = Alignment.CenterStart) {
                            Text(query.ifBlank { titles[index] }, fontSize = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                        }
                    }
                    itemsIndexed(section, key = { row, _ -> "$index:$row" }, contentType = { _, _ -> "row" }) { _, row ->
                        Row(Modifier.fillMaxWidth().height(47.dp)) {
                            row.forEach { entry ->
                                EmojiCell(entry, paint, Modifier.weight(1f), onEmoji)
                            }
                            if (row.size < columns) Spacer(Modifier.weight((columns - row.size).toFloat()))
                        }
                    }
                }
            }
            Spacer(Modifier.matchParentSize().drawBehind {
                if (grid.isScrollInProgress) {
                    val height = 8.dp.toPx()
                    val progress = grid.firstVisibleItemIndex.toFloat() / rowCount
                    drawRect(colors.onSurface.copy(alpha = 0.4f),
                        Offset(size.width - 4.dp.toPx(), (size.height - height) * progress),
                        Size(4.dp.toPx(), height))
                }
            })
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(footerHeight)
                    .graphicsLayer { translationY = footerOffset.value * size.height }
                    .background(colors.surfaceContainerLow).padding(top = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.weight(1.5f).fillMaxHeight().clickable(onClick = onKana), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.kana_keyboard), fontSize = 15.sp)
                }
                Icon(Icons.Outlined.EmojiEmotions, stringResource(R.string.emoji),
                    Modifier.weight(1f).fillMaxHeight().background(colors.primary, CircleShape).padding(9.dp),
                    tint = colors.onPrimary)
                val button = Modifier.weight(1f).fillMaxHeight().background(colors.surfaceContainerHigh, RoundedCornerShape(12.dp))
                val muted = colors.onSurface.copy(alpha = 0.28f)
                Icon(Icons.Rounded.Gif, stringResource(R.string.gif), button.padding(5.dp), tint = muted)
                Icon(Icons.Outlined.StickyNote2, stringResource(R.string.stickers), button.padding(8.dp), tint = muted)
                Box(button, contentAlignment = Alignment.Center) { Text(stringResource(R.string.emoticons), fontSize = 18.sp) }
                Icon(Icons.Outlined.StarOutline, stringResource(R.string.symbols),
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceContainerHigh).clickable {
                            starts[8]?.let { scope.launch { grid.animateScrollToItem(it) } }
                        }.padding(8.dp))
                Key(
                    weight = 1.3f,
                    background = colors.surfaceContainerLow,
                    onSwipeLeft = { onKey(Key.DeleteWord) },
                    onRelease = { onKey(Key.Backspace) },
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Backspace, stringResource(R.string.backspace), Modifier.size(26.dp))
                }
            }
        }
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back),
        Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick).padding(7.dp))
}

@Composable
private fun EmojiCell(entry: Emoji, paint: Paint, modifier: Modifier, onSelect: (String) -> Unit) {
    var expanded by remember(entry) { mutableStateOf(false) }
    val marker = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier.height(47.dp).semantics { contentDescription = entry.name }
            .combinedClickable(
                onClick = { onSelect(entry.glyph) },
                onLongClick = if (entry.variants.isEmpty()) null else ({ expanded = true }),
            ).drawWithCache {
                val baseline = (size.height - paint.ascent() - paint.descent()) / 2
                val corner = if (entry.variants.isEmpty()) null else {
                    val edge = 3.5.dp.toPx()
                    Path().apply {
                        moveTo(size.width - edge, size.height)
                        lineTo(size.width, size.height - edge)
                        lineTo(size.width, size.height)
                        close()
                    }
                }
                onDrawBehind {
                    drawContext.canvas.nativeCanvas.drawText(entry.glyph, center.x, baseline, paint)
                    if (corner != null) drawPath(corner, marker)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (expanded) {
            val emojiStyle = TextStyle(
                fontFamily = twemoji,
                fontSize = 34.sp,
                platformStyle = PlatformTextStyle(emojiSupportMatch = EmojiSupportMatch.None),
            )
            DropdownMenu(expanded = true, onDismissRequest = { expanded = false }) {
                entry.variants.chunked(5).forEach { row ->
                    Row {
                        row.forEach { glyph ->
                            Text(glyph, style = emojiStyle, modifier = Modifier.clickable {
                                onSelect(glyph)
                                expanded = false
                            }.padding(4.dp))
                        }
                    }
                }
            }
        }
    }
}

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
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(stringResource(R.string.emoji_search), Modifier.padding(start = 10.dp))
        }
        Column(Modifier.clip(RoundedCornerShape(16.dp)).background(colors.surfaceContainerHighest)) {
            LazyHorizontalGrid(GridCells.Fixed(2), Modifier.height(104.dp)) {
                items(entries) { entry ->
                    EmojiCell(entry, paint, Modifier.width(46.dp)) { onKey(Key.Emoji(it)) }
                }
            }
            Row(Modifier.fillMaxWidth().height(36.dp).background(colors.surfaceVariant).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, null, Modifier.size(18.dp))
                Text(query.ifEmpty { stringResource(R.string.search) }, Modifier.padding(start = 12.dp), maxLines = 1)
            }
        }
    }
}
