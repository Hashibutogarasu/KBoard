package com.karasu256.kboard.realtime

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import java.io.File

fun RealTimeConvertionDriver(context: Context): RealTimeConvertionDriver =
    ZenzRealTimeConvertionDriver(
        model = ZenzModel(modelFile = { copyModel(context) }),
        onError = { Log.w("KBoard", "Real time conversion unavailable", it) },
    )

private fun copyModel(
    context: Context,
    asset: String = "realtime/ggml-model-Q5_K_M.gguf",
    fileName: String = "zenz-v3.2-xsmall-Q5_K_M.gguf",
): File {
    val file = File(context.noBackupFilesDir, fileName)
    if (file.isFile) return file
    val target = AtomicFile(file)
    val stream = target.startWrite()
    try {
        context.assets.open(asset).use { it.copyTo(stream) }
        target.finishWrite(stream)
    } catch (e: Exception) {
        target.failWrite(stream)
        throw e
    }
    return file
}
