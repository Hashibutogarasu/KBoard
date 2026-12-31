package com.karasu256.kboard.shuntiime

import java.io.File

internal class ShuntiAsset(
    val path: String,
    val offset: Long,
    val length: Long,
    private val source: AutoCloseable? = null,
) : AutoCloseable {
    constructor(file: File) : this(file.absolutePath, 0, file.length())

    override fun close() {
        source?.close()
    }
}

internal class ShuntiModel(
    private val lex: () -> ShuntiAsset,
    private val model: () -> ShuntiAsset,
    private val threads: Int = 4,
    private val maxCandidates: Int = 10,
) {
    private var handle = 0L

    @Synchronized
    fun convert(leftContext: String, reading: String): List<String> {
        if (reading.isEmpty()) return emptyList()
        if (handle == 0L) load()
        return nativeConvert(handle, leftContext, reading, maxCandidates).toList()
    }

    @Synchronized
    fun tokenize(reading: String, text: String): List<Int> {
        if (reading.isEmpty() || text.isEmpty()) return emptyList()
        if (handle == 0L) load()
        return nativeTokenize(handle, reading, text).toList()
    }

    private fun load() {
        System.loadLibrary("shuntiime")
        lex().use { lexAsset ->
            model().use { modelAsset ->
                handle = nativeOpen(
                    lexAsset.path, lexAsset.offset, lexAsset.length,
                    modelAsset.path, modelAsset.offset, modelAsset.length,
                    threads,
                )
            }
        }
        check(handle != 0L)
    }

    private companion object {
        @JvmStatic
        external fun nativeOpen(
            lexPath: String,
            lexOffset: Long,
            lexLength: Long,
            modelPath: String,
            modelOffset: Long,
            modelLength: Long,
            threads: Int,
        ): Long

        @JvmStatic
        external fun nativeTokenize(handle: Long, reading: String, text: String): IntArray

        @JvmStatic
        external fun nativeConvert(handle: Long, leftContext: String, reading: String, maxCandidates: Int): Array<String>
    }
}
