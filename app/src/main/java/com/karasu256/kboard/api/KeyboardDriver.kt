package com.karasu256.kboard.api

import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key

interface KeyboardDriver : Driver, AutoCloseable {
    fun input(key: Key): Edit?
    fun previousWord(beforeCursor: String): String?
}
