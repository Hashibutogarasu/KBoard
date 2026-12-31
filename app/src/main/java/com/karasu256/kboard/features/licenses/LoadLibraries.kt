package com.karasu256.kboard.features.licenses

import android.content.Context
import com.karasu256.kboard.R
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library

fun loadLibraries(context: Context): List<Library> {
    val json = context.resources.openRawResource(R.raw.aboutlibraries).bufferedReader().use { it.readText() }
    return Libs.Builder().withJson(json).build().libraries.sortedBy { it.name.lowercase() }
}
