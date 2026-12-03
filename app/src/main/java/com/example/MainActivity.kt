package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.di.AppContainer
import com.example.ui.SmartRemoteApp
import com.example.ui.SmartRemoteViewModel
import com.example.ui.theme.SmartRemoteProTheme

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: SmartRemoteViewModel = viewModel(factory = SmartRemoteViewModel.Factory(appContainer))
            val prefs by vm.preferences.collectAsStateWithLifecycle()

            SmartRemoteProTheme(
                themeMode = prefs.themeMode,
                accentPreset = prefs.accentPreset
            ) {
                SmartRemoteApp(viewModel = vm)
            }
        }
    }
}
