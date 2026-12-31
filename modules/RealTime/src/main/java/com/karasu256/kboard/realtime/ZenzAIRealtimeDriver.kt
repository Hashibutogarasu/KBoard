package com.karasu256.kboard.realtime

internal class ZenzAIRealtimeDriver(
    private val model: ZenzModel,
    onError: (Throwable) -> Unit,
    debounceMillis: Long = 300,
    private val maxTokens: Int = 32,
) : AIRealtimeDriver(onError, debounceMillis) {
    override fun accepts(reading: String) = super.accepts(reading) && reading.all(::isConvertible)

    override fun cancel() {
        super.cancel()
        model.nextTicket()
    }

    override fun generate(reading: String, leftContext: String): String {
        model.load()
        val ticket = model.nextTicket()
        return model.generate(ticket, prompt(reading, leftContext), maxTokens)
    }

    override fun tokens(reading: String, text: String): List<Int> {
        model.load()
        return model.tokenize(text)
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
