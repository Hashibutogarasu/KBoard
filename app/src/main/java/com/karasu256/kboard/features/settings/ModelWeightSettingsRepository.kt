package com.karasu256.kboard.features.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.data.ModelWeights
import com.karasu256.kboard.features.storage.ModelWeightRepository

internal class ModelWeightSettingsRepository(
    private val repository: ModelWeightRepository,
    val range: IntRange = -5..5,
) : SettingsRepository {
    var saved by mutableStateOf(repository.load())
        private set
    var draft by mutableStateOf(saved)
        private set

    override val hasUnsavedChanges get() = draft != saved

    @Synchronized
    fun adjust(model: ConversionDriver, reading: String, text: String, delta: Int, tokens: List<Int>) {
        val edited = hasUnsavedChanges
        saved = saved.adjusted(model, reading, text, delta, tokens, range)
        draft = if (edited) draft.adjusted(model, reading, text, delta, tokens, range) else saved
        repository.save(saved)
    }

    fun setWeight(id: Int, weight: Int) {
        draft = draft.weighted(id, weight.coerceIn(range))
    }

    fun setShared(shared: Boolean) {
        draft = draft.copy(shared = shared)
    }

    fun remove(id: Int) {
        draft = draft.removed(id)
    }

    @Synchronized
    override fun save() {
        repository.save(draft)
        saved = draft
    }

    override fun reset() {
        draft = ModelWeights()
        save()
    }

    override fun discard() {
        draft = saved
    }
}
