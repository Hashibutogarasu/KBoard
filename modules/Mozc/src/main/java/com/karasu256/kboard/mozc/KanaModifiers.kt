package com.karasu256.kboard.mozc

import android.content.Context
import java.io.InputStream

fun loadKanaModifiers(context: Context): Map<Char, String> =
    readKanaModifiers(context.assets.open("mozc/flick.tsv"))

fun readKanaModifiers(table: InputStream): Map<Char, String> =
    table.bufferedReader().useLines { lines ->
        lines.map { it.split('\t') }
            .filter { it[0].length == 2 && it[0].endsWith('*') && it[2].isNotEmpty() }
            .associate { it[0].first() to it[2] }
    }
