package com.karasu256.kboard.features.realtime

import com.karasu256.kboard.api.Driver
import com.karasu256.kboard.realtime.RealTimeConvertionDriver

internal class RealTimeDriver(delegate: RealTimeConvertionDriver) :
    Driver, RealTimeConvertionDriver by delegate
