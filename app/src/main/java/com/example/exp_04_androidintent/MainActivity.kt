package com.example.exp_04_androidintent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.exp_04_androidintent.ui.screen.HomeScreen
import com.example.exp_04_androidintent.ui.screen.IntentToolboxScreen
import com.example.exp_04_androidintent.ui.screen.PhotoPickerScreen
import com.example.exp_04_androidintent.ui.theme.Exp_04_AndroidIntentTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Exp_04_AndroidIntentTheme {
                AppContent()
            }
        }
    }
}

private enum class Screen { Home, PhotoPicker, IntentToolbox }

@Composable
private fun AppContent() {
    var currentScreen by rememberSaveable { mutableStateOf(Screen.Home.name) }

    BackHandler(enabled = currentScreen != Screen.Home.name) {
        currentScreen = Screen.Home.name
    }

    when (Screen.valueOf(currentScreen)) {
        Screen.Home -> HomeScreen(
            onOpenPhotoPicker = { currentScreen = Screen.PhotoPicker.name },
            onOpenIntentToolbox = { currentScreen = Screen.IntentToolbox.name }
        )

        Screen.PhotoPicker -> PhotoPickerScreen(
            onBack = { currentScreen = Screen.Home.name }
        )

        Screen.IntentToolbox -> IntentToolboxScreen(
            onBack = { currentScreen = Screen.Home.name }
        )
    }
}
