package com.karasu256.kboard.mozc

import java.io.File

class MozcFiles(
    val profile: File,
    val dictionary: File,
    val kanaModifiers: Map<Char, String>,
)
