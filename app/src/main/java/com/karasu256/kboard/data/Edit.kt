package com.karasu256.kboard.data

data class Edit(val committed: String, val composing: String, val replaces: String = "")
