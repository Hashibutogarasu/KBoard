package com.karasu256.kboard

import android.app.Application
import com.karasu256.kboard.features.realtime.RealTimeDriver
import com.karasu256.kboard.features.settings.AppSettings
import com.karasu256.kboard.realtime.RealTimeConvertionDriver

class KBoardApplication : Application() {
    internal val settings by lazy { AppSettings(this) }
    internal val realTimeConvertionDriver by lazy { RealTimeDriver(RealTimeConvertionDriver(this)) }
}
