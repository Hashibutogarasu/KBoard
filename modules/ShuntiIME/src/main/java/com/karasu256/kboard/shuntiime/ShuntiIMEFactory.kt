package com.karasu256.kboard.shuntiime

import android.content.Context
import android.util.Log

fun ShuntiIME(context: Context): ShuntiIME = ShuntiAIRealtimeDriver(
    ShuntiModel(
        lex = { openAsset(context, "shunti/kkc_lex.bin") },
        model = { openAsset(context, "shunti/kkc_model.bin") },
    ),
    onError = { Log.w("KBoard", "shunti IME unavailable", it) },
)

private fun openAsset(context: Context, name: String): ShuntiAsset {
    val descriptor = context.assets.openFd(name)
    return ShuntiAsset(
        "/proc/self/fd/${descriptor.parcelFileDescriptor.fd}",
        descriptor.startOffset,
        descriptor.length,
        descriptor,
    )
}
