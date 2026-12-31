package com.google.android.apps.inputmethod.libs.mozc.session

internal object MozcJni {
    @JvmStatic external fun initialize(): Boolean
    @JvmStatic external fun onPostLoad(profile: String, dictionary: String): Boolean
    @JvmStatic external fun evalCommand(command: ByteArray): ByteArray
    @JvmStatic external fun getDataVersion(): String
}
