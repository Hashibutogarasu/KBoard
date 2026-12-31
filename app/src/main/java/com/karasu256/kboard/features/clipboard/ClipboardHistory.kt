package com.karasu256.kboard.features.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.data.ClipboardEntry

internal class ClipboardHistory(
    private val clipboard: ClipboardManager,
    private val limit: Int = 30,
) : AutoCloseable {
    var entries by mutableStateOf(emptyList<ClipboardEntry>())
        private set
    private val listener = ClipboardManager.OnPrimaryClipChangedListener(::refresh)

    init {
        clipboard.addPrimaryClipChangedListener(listener)
        refresh()
    }

    fun refresh() {
        val clip = clipboard.primaryClip ?: return
        val sensitive = clip.description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) == true
        val added = (0 until clip.itemCount)
            .mapNotNull { clip.getItemAt(it).text?.toString() }
            .filter { it.isNotEmpty() }
            .distinct()
            .map { ClipboardEntry(it, sensitive) }
        if (added.isEmpty()) return
        val texts = added.map { it.text }.toSet()
        entries = (added + entries.filterNot { it.text in texts }).take(limit)
    }

    fun remove(entry: ClipboardEntry) {
        val clip = clipboard.primaryClip
        if (clip != null && (0 until clip.itemCount).any { clip.getItemAt(it).text?.toString() == entry.text }) {
            clearPrimaryClip()
        }
        entries = entries.filterNot { it.text == entry.text }
    }

    fun clear() {
        clearPrimaryClip()
        entries = emptyList()
    }

    private fun clearPrimaryClip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) clipboard.clearPrimaryClip()
        else clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
    }

    override fun close() = clipboard.removePrimaryClipChangedListener(listener)
}
