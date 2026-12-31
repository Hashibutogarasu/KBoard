package com.karasu256.kboard.ui.activities

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.karasu256.kboard.ui.screens.KeyboardPreviewScreen
import com.karasu256.kboard.ui.theme.KBoardTheme

class KeyboardPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KBoardTheme { KeyboardPreviewScreen() }
        }
    }
}
