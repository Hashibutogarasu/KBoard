package com.karasu256.kboard.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.RecentEmoji
import com.karasu256.kboard.ui.components.CategoryFooter
import com.karasu256.kboard.ui.components.CategoryKeyboard
import com.karasu256.kboard.ui.components.CategoryPage
import com.karasu256.kboard.ui.components.CategoryTab

@Composable
internal fun SymbolKeyboard(
    recent: RecentEmoji,
    onBack: () -> Unit,
    keyboardLabel: String,
    onKeyboard: () -> Unit,
    onEmoji: () -> Unit,
    onKey: (Key) -> Unit,
) {
    val icons = remember {
        with(Icons.Rounded) {
            listOf(AccessTimeFilled, Numbers, DataArray, SwapHoriz, Calculate, Functions, Category, MoreHoriz)
        }
    }
    val titles = stringArrayResource(R.array.symbol_categories)
    val sets = stringArrayResource(R.array.symbol_sets)
    val sections = remember(recent, sets) {
        buildMap {
            if (recent.values.isNotEmpty()) put(0, recent.values)
            sets.forEachIndexed { index, symbols -> put(index + 1, symbols.split(' ')) }
        }
    }
    CategoryKeyboard(
        tabs = icons.mapIndexed { index, icon -> CategoryTab(icon, titles[index]) },
        sections = sections,
        onBack = onBack,
        cell = { symbol, modifier ->
            Box(
                modifier.fillMaxHeight().clickable { onKey(Key.Symbol(symbol)) },
                contentAlignment = Alignment.Center,
            ) {
                Text(symbol, fontSize = 22.sp)
            }
        },
        footer = {
            CategoryFooter(
                page = CategoryPage.Symbols,
                keyboardLabel = keyboardLabel,
                onKeyboard = onKeyboard,
                onSelect = { if (it == CategoryPage.Emoji) onEmoji() },
                onKey = onKey,
            )
        },
    )
}
