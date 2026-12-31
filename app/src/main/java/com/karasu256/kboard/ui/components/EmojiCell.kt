package com.karasu256.kboard.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.EmojiSupportMatch
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.data.Emoji
import com.karasu256.kboard.ui.theme.KBoardTheme
import com.karasu256.kboard.ui.theme.KeyboardFonts.twemoji

@Composable
internal fun rememberEmojiPaint(): Paint {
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
internal fun EmojiCell(entry: Emoji, paint: Paint, modifier: Modifier, onSelect: (String) -> Unit) {
    var expanded by remember(entry) { mutableStateOf(false) }
    val marker = KBoardTheme.colors.contentVariant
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
