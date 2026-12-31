package com.karasu256.kboard.features.shuntiime

import com.karasu256.kboard.api.Driver
import com.karasu256.kboard.shuntiime.ShuntiIME

internal class ShuntiIMEDriver(delegate: ShuntiIME) :
    Driver, ShuntiIME by delegate
