package com.karasu256.kboard.data

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.karasu256.kboard.api.Driver

data class RegisteredDriver(
    val driver: ConversionDriver,
    val type: Class<out Driver>,
    val icon: ImageVector,
    @param:StringRes val label: Int,
    @param:StringRes val description: Int? = null,
    val enabledByDefault: Boolean = true,
)
