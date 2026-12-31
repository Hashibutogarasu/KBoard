package com.karasu256.kboard.data

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector

data class RegisteredDriver(
    val driver: ConversionDriver,
    val icon: ImageVector,
    @param:StringRes val label: Int,
    @param:StringRes val description: Int? = null,
    val converts: Boolean = true,
)
