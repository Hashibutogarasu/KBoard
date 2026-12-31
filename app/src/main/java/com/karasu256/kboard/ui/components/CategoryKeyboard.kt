package com.karasu256.kboard.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.clickable
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.withoutVisualEffect
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.ui.theme.KBoardTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

internal data class CategoryTab(val icon: ImageVector, val title: String)

@Composable
private fun CategoryBar(
    tabs: List<CategoryTab>,
    selected: State<Int>,
    state: LazyListState,
    enabled: (Int) -> Boolean,
    highlighted: Boolean,
    onSelect: (Int) -> Unit,
    search: (@Composable () -> Unit)?,
) {
    val colors = KBoardTheme.colors
    val leading = if (search == null) 0 else 1
    val indicator = animateFloatAsState(
        selected.value.toFloat(),
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "category",
    )
    val overscroll = rememberOverscrollEffect()
    LazyRow(
        overscrollEffect = overscroll?.withoutVisualEffect(),
        modifier = Modifier.clipToBounds().overscroll(overscroll).drawBehind {
            if (!highlighted) return@drawBehind
            val layout = state.layoutInfo
            val tab = layout.visibleItemsInfo.firstOrNull { it.index >= leading } ?: return@drawBehind
            val radius = 17.dp.toPx()
            val x = tab.offset - layout.viewportStartOffset +
                (indicator.value - (tab.index - leading)) * tab.size
            drawCircle(colors.highlight, radius, Offset(x + radius, size.height / 2))
        },
        state = state,
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(start = if (search == null) 8.dp else 0.dp, end = 14.dp),
    ) {
        if (search != null) {
            item {
                Box(
                    Modifier.padding(horizontal = 8.dp).size(110.dp, 34.dp).layout { measurable, constraints ->
                        val limit = constraints.maxWidth - 34.dp.roundToPx()
                        val collapse = if (state.firstVisibleItemIndex > 0) limit
                        else state.firstVisibleItemScrollOffset.coerceAtMost(limit)
                        val placeable = measurable.measure(
                            Constraints.fixed(constraints.maxWidth - collapse, constraints.maxHeight)
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(collapse, 0) }
                    }
                ) {
                    search()
                }
            }
        }
        items(tabs.size) { index ->
            val tint by animateColorAsState(
                if (highlighted && index == selected.value) colors.highlightContent else colors.inactiveContent,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "tint",
            )
            Box(
                Modifier.padding(end = 1.5.dp).size(34.dp).clip(CircleShape)
                    .clickable(enabled = enabled(index)) { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(tabs[index].icon, tabs[index].title, Modifier.size(18.dp), tint = tint)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun <T> CategoryKeyboard(
    tabs: List<CategoryTab>,
    sections: Map<Int, List<T>>,
    onBack: () -> Unit,
    cell: @Composable (T, Modifier) -> Unit,
    footer: @Composable RowScope.() -> Unit,
    search: (@Composable () -> Unit)? = null,
    filter: String = "",
) {
    val colors = KBoardTheme.colors
    val columns = 9
    val footerHeight = 45.dp
    val leading = if (search == null) 0 else 1
    val rows = remember(sections) { sections.mapValues { it.value.chunked(columns) } }
    val starts = remember(rows) {
        var index = 0
        rows.mapValues { (_, entries) -> index.also { index += entries.size + 1 } }
    }
    val grid = rememberLazyListState(cacheWindow = remember { LazyLayoutCacheWindow(ahead = 240.dp, behind = 120.dp) })
    val bar = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val selected = remember(starts) {
        derivedStateOf { starts.keys.lastOrNull { starts.getValue(it) <= grid.firstVisibleItemIndex } ?: 0 }
    }
    LaunchedEffect(selected) {
        snapshotFlow { selected.value }.collectLatest { category ->
            val layout = bar.layoutInfo
            if (category <= 1) bar.animateScrollToItem(0)
            else if (layout.visibleItemsInfo.none {
                it.index == category + leading && it.offset >= 0 && it.offset + it.size <= layout.viewportEndOffset
            }) {
                bar.animateScrollToItem(category + leading - 1)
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
    val rowCount = remember(rows) {
        rows.values.sumOf { it.size + 1 }.coerceAtLeast(1)
    }
    Column(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
            .padding(bottom = 14.dp)
            .height(275.dp),
    ) {
        Row(Modifier.height(44.dp).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            CategoryBar(
                tabs = tabs,
                selected = selected,
                state = bar,
                enabled = { filter.isBlank() && it in starts },
                highlighted = filter.isBlank(),
                onSelect = { scope.launch { grid.scrollToItem(starts.getValue(it)) } },
                search = search,
            )
        }
        Box(Modifier.weight(1f).clipToBounds()) {
            LazyColumn(
                state = grid,
                contentPadding = PaddingValues(start = 5.dp, end = 5.dp, bottom = footerHeight),
                modifier = Modifier.fillMaxSize(),
            ) {
                rows.forEach { (index, section) ->
                    item(key = index, contentType = "header") {
                        Box(Modifier.height(24.dp).padding(start = 7.dp), contentAlignment = Alignment.CenterStart) {
                            Text(
                                filter.ifBlank { tabs[index].title },
                                fontSize = 11.sp,
                                color = colors.contentVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    itemsIndexed(section, key = { row, _ -> "$index:$row" }, contentType = { _, _ -> "row" }) { _, row ->
                        Row(
                            Modifier.fillMaxWidth().height(47.dp)
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
                        ) {
                            row.forEach { entry -> cell(entry, Modifier.weight(1f)) }
                            if (row.size < columns) Spacer(Modifier.weight((columns - row.size).toFloat()))
                        }
                    }
                }
            }
            Spacer(Modifier.matchParentSize().drawBehind {
                if (grid.isScrollInProgress) {
                    val height = 8.dp.toPx()
                    val progress = grid.firstVisibleItemIndex.toFloat() / rowCount
                    drawRect(colors.scrollbar,
                        Offset(size.width - 4.dp.toPx(), (size.height - height) * progress),
                        Size(4.dp.toPx(), height))
                }
            })
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(footerHeight)
                    .graphicsLayer { translationY = footerOffset.value * size.height }
                    .background(colors.emojiBackground).padding(top = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                content = footer,
            )
        }
    }
}
