package com.karasu256.kboard.mozc

import android.content.Context
import android.util.AtomicFile
import java.io.File

fun MozcSession(context: Context, alphabet: Boolean = false): MozcSession =
    MozcSession(installFiles(context.applicationContext), alphabet)

private fun installFiles(context: Context): MozcFiles {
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
    return MozcFiles(profile, dictionary, loadKanaModifiers(context))
}
