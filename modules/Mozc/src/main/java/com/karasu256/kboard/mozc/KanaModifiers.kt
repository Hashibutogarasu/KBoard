package com.karasu256.kboard.mozc

import android.content.Context

fun loadKanaModifiers(context: Context): Map<Char, String> =
    context.assets.open("mozc/flick.tsv").bufferedReader().useLines { lines ->
        lines.map { it.split('\t') }
            .filter { it[0].length == 2 && it[0].endsWith('*') && it[2].isNotEmpty() }
            .associate { it[0].first() to it[2] }
    }
