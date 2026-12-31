package com.karasu256.kboard.mozc

import android.content.Context
import android.util.AtomicFile
import com.google.android.apps.inputmethod.libs.mozc.session.MozcJni
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.Capability
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.Command
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.CompositionMode
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.Input
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.KeyEvent
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.Output
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.Request
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.SessionCommand
import java.io.File

class MozcSession(context: Context, private val alphabet: Boolean = false) : AutoCloseable {
    data class Candidate(val id: Int, val text: String)

    private var id = 0L
    private var output = Output.getDefaultInstance()

    val composing get() = output.preedit.segmentList.joinToString("") { it.value }
    val committed get() = output.result.value
    val candidates: List<Candidate>
        get() = output.allCandidateWords.candidatesList
            .filter { it.hasId() && it.value.isNotEmpty() }
            .map { Candidate(it.id, it.value) }

    init {
        load(context.applicationContext)
        id = send(Input.CommandType.CREATE_SESSION) {
            capability = Capability.newBuilder()
                .setTextDeletion(Capability.TextDeletionCapabilityType.DELETE_PRECEDING_TEXT)
                .build()
        }.id
        check(id != 0L)
        try {
            send(Input.CommandType.SET_REQUEST) {
                request = Request.newBuilder()
                    .setMixedConversion(true)
                    .setEmojiRewriterCapability(Request.RewriterCapability.ALL_VALUE)
                    .setIsIncognitoMode(true)
                    .apply {
                        if (alphabet) {
                            setSpecialRomanjiTable(Request.SpecialRomanjiTable.QWERTY_MOBILE_TO_HALFWIDTHASCII)
                        }
                    }
                    .build()
            }
        } catch (e: Exception) {
            close()
            throw e
        }
    }

    fun type(text: String) = press {
        keyString = text
        inputStyle = KeyEvent.InputStyle.AS_IS
    }

    fun typeRoman(character: Char) = press { keyCode = character.code }

    fun modifyKana() {
        if (output.preedit.hasHighlightedPosition()) return
        val current = composing.lastOrNull() ?: return
        val replacement = kanaModifiers[current] ?: return
        backspace()
        type(replacement)
    }

    fun backspace() = press { specialKey = KeyEvent.SpecialKey.BACKSPACE }
    fun convert() = press { specialKey = KeyEvent.SpecialKey.SPACE }

    fun cancel() {
        output = send(Input.CommandType.SEND_COMMAND) {
            command = SessionCommand.newBuilder().setType(SessionCommand.CommandType.RESET_CONTEXT).build()
        }
    }

    fun undo(): Boolean {
        val text = committed
        if (text.isEmpty() || composing.isNotEmpty()) return false
        val response = send(Input.CommandType.SEND_COMMAND) {
            command = SessionCommand.newBuilder().setType(SessionCommand.CommandType.UNDO).build()
        }
        val range = response.deletionRange
        if (range.length != text.codePointCount(0, text.length) || range.offset != -range.length) {
            cancel()
            return false
        }
        output = response
        return true
    }

    fun previousWord(beforeCursor: String): String? {
        val trimmed = beforeCursor.trimEnd()
        if (trimmed.isEmpty()) return beforeCursor.ifEmpty { null }
        val text = trimmed.takeLastWhile { !it.isWhitespace() }
        val analysis = send(Input.CommandType.CREATE_SESSION, 0L).id
        check(analysis != 0L)
        try {
            send(Input.CommandType.SET_REQUEST, analysis) {
                request = Request.newBuilder().setIsIncognitoMode(true).build()
            }
            val result = send(Input.CommandType.SEND_COMMAND, analysis) {
                command = SessionCommand.newBuilder()
                    .setType(SessionCommand.CommandType.CONVERT_REVERSE)
                    .setText(text)
                    .build()
            }
            val segments = result.preedit.segmentList
            val last = segments.lastOrNull() ?: return null
            val suffix = when {
                segments.size == 1 -> text
                last.value.isNotEmpty() && text.endsWith(last.value) -> last.value
                last.key.isNotEmpty() && text.endsWith(last.key) -> last.key
                else -> {
                    val prefix = segments.dropLast(1).joinToString("") { it.value }
                    if (prefix.isEmpty() || !text.startsWith(prefix)) return null
                    text.removePrefix(prefix)
                }
            }
            return suffix + beforeCursor.substring(trimmed.length)
        } finally {
            send(Input.CommandType.DELETE_SESSION, analysis)
        }
    }

    fun submit() {
        output = send(Input.CommandType.SEND_COMMAND) {
            command = SessionCommand.newBuilder().setType(SessionCommand.CommandType.SUBMIT).build()
        }
    }

    fun select(candidateId: Int) {
        output = send(Input.CommandType.SEND_COMMAND) {
            command = SessionCommand.newBuilder()
                .setType(SessionCommand.CommandType.SUBMIT_CANDIDATE)
                .setId(candidateId)
                .build()
        }
    }

    private fun press(configure: KeyEvent.Builder.() -> Unit) {
        output = send(Input.CommandType.SEND_KEY) {
            key = KeyEvent.newBuilder()
                .setActivated(true)
                .setMode(if (alphabet) CompositionMode.HALF_ASCII else CompositionMode.HIRAGANA)
                .apply(configure)
                .build()
        }
    }

    private fun send(type: Input.CommandType, sessionId: Long = id, configure: Input.Builder.() -> Unit = {}): Output {
        check(sessionId != 0L || type == Input.CommandType.CREATE_SESSION)
        val input = Input.newBuilder().setType(type).setId(sessionId).apply(configure)
        val command = Command.newBuilder().setInput(input).build()
        val response = synchronized(MozcJni) {
            Command.parseFrom(MozcJni.evalCommand(command.toByteArray()))
        }
        check(response.hasOutput() && response.output.errorCode == Output.ErrorCode.SESSION_SUCCESS)
        return response.output
    }

    override fun close() {
        if (id == 0L) return
        send(Input.CommandType.DELETE_SESSION)
        id = 0L
        output = Output.getDefaultInstance()
    }

    private companion object {
        lateinit var kanaModifiers: Map<Char, String>

        @Synchronized
        fun load(context: Context) {
            if (::kanaModifiers.isInitialized) return
            val profile = File(context.noBackupFilesDir, "mozc")
            check(profile.isDirectory || profile.mkdirs())
            val dictionary = File(profile, "mozc-25fd28cb.data")
            if (!dictionary.isFile) {
                val file = AtomicFile(dictionary)
                val stream = file.startWrite()
                try {
                    context.assets.open("mozc/mozc.data").use { it.copyTo(stream) }
                    file.finishWrite(stream)
                } catch (e: Exception) {
                    file.failWrite(stream)
                    throw e
                }
            }
            System.loadLibrary("mozc")
            check(MozcJni.initialize())
            check(MozcJni.onPostLoad(profile.absolutePath, dictionary.absolutePath))
            check(MozcJni.getDataVersion().isNotEmpty())
            kanaModifiers = context.assets.open("mozc/flick.tsv").bufferedReader().useLines { lines ->
                lines.map { it.split('\t') }
                    .filter { it[0].length == 2 && it[0].endsWith('*') && it[2].isNotEmpty() }
                    .associate { it[0].first() to it[2] }
            }
        }
    }
}
