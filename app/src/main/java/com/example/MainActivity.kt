package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.game.SkyBlasterViewModel
import com.example.ui.screens.SkyBlasterScreen
import com.example.ui.theme.SkyBlasterTheme

class MainActivity : ComponentActivity() {
    private val viewModel: SkyBlasterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            SkyBlasterTheme {
                SkyBlasterScreen(viewModel = viewModel)
            }
        }
    }
}
