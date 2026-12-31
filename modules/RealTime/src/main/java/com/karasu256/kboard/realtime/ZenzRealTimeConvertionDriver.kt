package com.karasu256.kboard.realtime

import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

internal class ZenzRealTimeConvertionDriver(
    private val model: ZenzModel,
    private val onError: (Throwable) -> Unit,
    private val debounceMillis: Long = 300,
    private val maxTokens: Int = 32,
    private val contextLength: Int = 40,
) : RealTimeConvertionDriver {
    private val worker = Executors.newSingleThreadScheduledExecutor()
    private var pending: Future<*>? = null
    private var available = true

    override fun convert(reading: String, leftContext: String, onResult: (String) -> Unit) {
        cancel()
        if (reading.length <= 1 || !reading.all(::isConvertible)) return
        pending = worker.schedule({
            val result = generate(reading, leftContext.takeLast(contextLength))
            if (result.isNotEmpty()) onResult(result)
        }, debounceMillis, TimeUnit.MILLISECONDS)
    }

    override fun cancel() {
        pending?.cancel(false)
        pending = null
        model.nextTicket()
    }

    private fun generate(reading: String, leftContext: String): String {
        if (!available) return ""
        return try {
            model.load()
            val ticket = model.nextTicket()
            model.generate(ticket, prompt(reading, leftContext), maxTokens)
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

    private fun prompt(reading: String, leftContext: String): String {
        val context = leftContext.filterNot { it == '\n' || it == '\r' }.replace(' ', '\u3000')
        return "\uEE02$context\uEE00${toKatakana(reading)}\uEE01"
    }

    private fun toKatakana(text: String) =
        text.map { if (it in '\u3041'..'\u3096') it + 0x60 else it }.joinToString("")

    private fun isConvertible(character: Char) =
        Character.UnicodeScript.of(character.code) == Character.UnicodeScript.HIRAGANA ||
            character == 'ー' || !character.isLetterOrDigit()
}
