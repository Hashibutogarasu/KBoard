package com.karasu256.kboard.features.storage

interface PreferenceRepository {
    fun boolean(key: String): Boolean?
    fun int(key: String): Int?
    fun string(key: String): String?
    fun strings(key: String): Set<String>?

    fun setBoolean(key: String, value: Boolean?)
    fun setInt(key: String, value: Int?)
    fun setString(key: String, value: String?)
    fun setStrings(key: String, value: Set<String>?)
}
