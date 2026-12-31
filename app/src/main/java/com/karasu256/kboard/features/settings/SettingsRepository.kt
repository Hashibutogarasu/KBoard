package com.karasu256.kboard.features.settings

internal interface SettingsRepository {
    val hasUnsavedChanges: Boolean

    fun save()

    fun reset()

    fun discard()
}
