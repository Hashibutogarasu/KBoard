package com.karasu256.kboard.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.ClipboardEntry
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.ui.components.BackButton
import com.karasu256.kboard.ui.components.ChipIconButton
import com.karasu256.kboard.ui.theme.KBoardTheme

@Composable
private fun DeleteBackground() {
    Row(
        Modifier.fillMaxSize()
            .background(KBoardTheme.colors.delete, MaterialTheme.shapes.medium)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Delete, stringResource(R.string.backspace), tint = KBoardTheme.colors.deleteContent)
        Icon(Icons.Outlined.Delete, null, tint = KBoardTheme.colors.deleteContent)
    }
}

@Composable
internal fun ClipboardKeyboard(
    entries: List<ClipboardEntry>,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onDelete: (ClipboardEntry) -> Unit,
    onKey: (Key) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val shrink = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val clear: () -> Unit = {
        if (!scale.isRunning) {
            scope.launch {
                try {
                    scale.animateTo(0f, shrink)
                } finally {
                    onClear()
                }
                scale.snapTo(1f)
            }
        }
    }
    Column(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
            .padding(bottom = 14.dp)
            .height(275.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(onBack)
            Text(
                stringResource(R.string.clipboard),
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            ChipIconButton(Icons.Outlined.Delete, stringResource(R.string.clear_clipboard), clear)
        }
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.clipboard_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = KBoardTheme.colors.contentVariant,
                )
            }
            return@Column
        }
        val overscroll = rememberOverscrollEffect()
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize()
                .clipToBounds()
                .overscroll(overscroll)
                .scrollable(
                    state = rememberScrollableState { 0f },
                    orientation = Orientation.Vertical,
                    overscrollEffect = overscroll,
                ),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(entries, key = { it.text }) { entry ->
                SwipeToDismissBox(
                    state = rememberSwipeToDismissBoxState(),
                    backgroundContent = { DeleteBackground() },
                    modifier = Modifier.animateItem().graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        alpha = scale.value.coerceIn(0f, 1f)
                    },
                    onDismiss = { onDelete(entry) },
                ) {
                    Surface(
                        onClick = { onKey(Key.Paste(entry.text)) },
                        modifier = Modifier.fillMaxWidth().height(64.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = KBoardTheme.colors.key,
                        contentColor = KBoardTheme.colors.keyContent,
                    ) {
                        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                            Text(
                                if (entry.sensitive) stringResource(R.string.masked_text) else entry.text,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
