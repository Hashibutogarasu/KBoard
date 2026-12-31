package com.karasu256.kboard

import android.app.Application
import com.karasu256.kboard.features.realtime.ZenzDriver
import com.karasu256.kboard.features.settings.AppSettings
import com.karasu256.kboard.features.shuntiime.ShuntiIMEDriver
import com.karasu256.kboard.realtime.ZenzRealtimeDriver
import com.karasu256.kboard.shuntiime.ShuntiIME

class KBoardApplication : Application() {
    internal val settings by lazy { AppSettings(this) }
    internal val zenzDriver by lazy { ZenzDriver(ZenzRealtimeDriver(this)) }
    internal val shuntiIMEDriver by lazy { ShuntiIMEDriver(ShuntiIME(this)) }
}
