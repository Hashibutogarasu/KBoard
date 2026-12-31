package com.karasu256.kboard.realtime

import java.io.File

internal class ZenzModel(
    private val modelFile: () -> File,
    private val contextSize: Int = 512,
) {
    @Volatile
    private var handle = 0L

    fun load() {
        if (handle != 0L) return
        System.loadLibrary("realtime")
        handle = nativeLoad(modelFile().absolutePath.encodeToByteArray(), contextSize)
        check(handle != 0L)
    }

    fun nextTicket(): Long = if (handle == 0L) 0L else nativeNextTicket(handle)

    fun generate(ticket: Long, prompt: String, maxTokens: Int): String =
        nativeGenerate(handle, ticket, prompt.encodeToByteArray(), maxTokens).decodeToString()

    private external fun nativeLoad(path: ByteArray, contextSize: Int): Long
    private external fun nativeNextTicket(handle: Long): Long
    private external fun nativeGenerate(handle: Long, ticket: Long, prompt: ByteArray, maxTokens: Int): ByteArray
}
