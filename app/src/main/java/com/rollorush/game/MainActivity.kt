package com.rollorush.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rollorush.game.ui.GameViewModel
import com.rollorush.game.ui.screens.GameScreen
import com.rollorush.game.ui.theme.PufflesRushTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PufflesRushTheme {
                val gameViewModel: GameViewModel = viewModel()
                GameScreen(viewModel = gameViewModel)
            }
        }
    }
}
