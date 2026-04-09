package com.nautoshark.nmeareader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.nautoshark.nmeareader.manager.NMEAStreamViewModel
import com.nautoshark.nmeareader.ui.screens.MainScreen
import com.nautoshark.nmeareader.ui.theme.NMEAReaderTheme

class MainActivity : ComponentActivity() {
    private val viewModel: NMEAStreamViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MainScreen(viewModel = viewModel)
        }
    }
}
