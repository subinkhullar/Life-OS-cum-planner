package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.LifeOSAppShell
import com.example.ui.theme.LifeOSTheme
import com.example.viewmodel.LifeOSViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: LifeOSViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            LifeOSTheme(settings = state.settings) {
                LifeOSAppShell(vm = vm)
            }
        }
    }
}
