package com.karasu256.kboard

import android.app.Application
import com.karasu256.kboard.features.settings.AppSettings

class KBoardApplication : Application() {
    internal val settings by lazy { AppSettings(this) }
}
