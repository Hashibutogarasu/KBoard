package com.karasu256.kboard.realtime

import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

abstract class AIRealtimeDriver(
    private val onError: (Throwable) -> Unit,
    private val debounceMillis: Long = 300,
    private val contextLength: Int = 40,
) : IAIRealtimeDriver {
    private val worker = Executors.newSingleThreadScheduledExecutor()
    private var pending: Future<*>? = null
    private var available = true

    protected abstract fun generate(reading: String, leftContext: String): String

    protected abstract fun tokens(reading: String, text: String): List<Int>

    protected open fun accepts(reading: String): Boolean = reading.length > 1

    override fun tokenize(reading: String, text: String): List<Int> {
        if (!available) return emptyList()
        return try {
            tokens(reading, text)
        } catch (error: LinkageError) {
            disable(error)
            emptyList()
        } catch (error: Exception) {
            disable(error)
            emptyList()
        }
    }

    override fun convert(reading: String, leftContext: String, onResult: (String) -> Unit) {
        cancel()
        if (!accepts(reading)) return
        pending = worker.schedule({
            val result = attempt(reading, leftContext.takeLast(contextLength))
            if (result.isNotEmpty()) onResult(result)
        }, debounceMillis, TimeUnit.MILLISECONDS)
    }

    override fun cancel() {
        pending?.cancel(false)
        pending = null
    }

    private fun attempt(reading: String, leftContext: String): String {
        if (!available) return ""
        return try {
            generate(reading, leftContext)
        } catch (error: LinkageError) {
            disable(error)
        } catch (error: Exception) {
            disable(error)
        }
    }

    private fun disable(error: Throwable): String {
        onError(error)
        available = false
        return ""
    }
}
