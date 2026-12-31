package com.karasu256.kboard.mozc

import android.content.Context
import android.util.AtomicFile
import com.google.android.apps.inputmethod.libs.mozc.session.MozcJni
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.Command
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.CompositionMode
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.Input
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.KeyEvent
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.Output
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.Request
import org.mozc.android.inputmethod.japanese.protobuf.ProtoCommands.SessionCommand
import java.io.File
import java.text.Normalizer

class MozcSession(context: Context) : AutoCloseable {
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
        id = send(Input.CommandType.CREATE_SESSION).id
        check(id != 0L)
        try {
            send(Input.CommandType.SET_REQUEST) {
                request = Request.newBuilder()
                    .setMixedConversion(true)
                    .setSpecialRomanjiTable(Request.SpecialRomanjiTable.FLICK_TO_HIRAGANA)
                    .setEmojiRewriterCapability(Request.RewriterCapability.ALL_VALUE)
                    .setIsIncognitoMode(true)
                    .build()
            }
        } catch (e: Exception) {
            close()
            throw e
        }
    }

    fun type(text: String) {
        val code = flickCodes[text] ?: flickCodes[Normalizer.normalize(text, Normalizer.Form.NFKC)]
        press {
            if (code != null) {
                keyCode = code
            } else {
                keyString = text
                inputStyle = KeyEvent.InputStyle.AS_IS
            }
        }
    }

    fun modifyKana() = press { keyCode = '*'.code }
    fun backspace() = press { specialKey = KeyEvent.SpecialKey.BACKSPACE }
    fun convert() = press { specialKey = KeyEvent.SpecialKey.SPACE }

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
                .setMode(CompositionMode.HIRAGANA)
                .apply(configure)
                .build()
        }
    }

    private fun send(type: Input.CommandType, configure: Input.Builder.() -> Unit = {}): Output {
        check(id != 0L || type == Input.CommandType.CREATE_SESSION)
        val input = Input.newBuilder().setType(type).setId(id).apply(configure)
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
        lateinit var flickCodes: Map<String, Int>

        @Synchronized
        fun load(context: Context) {
            if (::flickCodes.isInitialized) return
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
            flickCodes = context.assets.open("mozc/flick.tsv").bufferedReader().useLines { lines ->
                lines.map { it.split('\t') }
                    .filter { it[0].length == 1 && it[2].isNotEmpty() }
                    .associate { it[2] to it[0].single().code }
            }
        }
    }
}
