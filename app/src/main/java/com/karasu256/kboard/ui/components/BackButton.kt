package com.karasu256.kboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R
import com.karasu256.kboard.ui.theme.KBoardTheme

@Composable
internal fun ChipIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Icon(icon, description,
        Modifier.size(34.dp).clip(CircleShape).background(KBoardTheme.colors.chip)
            .clickable(onClick = onClick).padding(7.dp))
}

@Composable
internal fun BackButton(onClick: () -> Unit) {
    ChipIconButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), onClick)
}
