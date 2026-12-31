package com.karasu256.kboard.features.realtime

import com.karasu256.kboard.api.Driver
import com.karasu256.kboard.realtime.IAIRealtimeDriver

internal class ZenzDriver(delegate: IAIRealtimeDriver) :
    Driver, IAIRealtimeDriver by delegate
