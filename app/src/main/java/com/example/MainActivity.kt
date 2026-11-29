package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ui.PosViewModel
import com.example.ui.Screen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.PrinterSettingsScreen
import com.example.ui.screens.ReceiptScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PosViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val currentScreen by viewModel.currentScreen.collectAsState()

                    when (currentScreen) {
                        is Screen.Login -> LoginScreen(viewModel)
                        is Screen.Menu -> MenuScreen(viewModel)
                        is Screen.Cart -> CartScreen(viewModel)
                        is Screen.Checkout -> CheckoutScreen(viewModel)
                        is Screen.Receipt -> ReceiptScreen(viewModel)
                        is Screen.Reports -> ReportsScreen(viewModel)
                        is Screen.Inventory -> InventoryScreen(viewModel)
                        is Screen.Printers -> PrinterSettingsScreen(viewModel)
                    }
                }
            }
        }
    }
}
