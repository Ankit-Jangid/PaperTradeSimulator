package com.example.papertradingsimulator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.papertradingsimulator.ui.TradingViewModel
import com.example.papertradingsimulator.ui.components.TradingScreen
import com.example.papertradingsimulator.ui.theme.PaperTradingSimulatorTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PaperTradingSimulatorTheme {
                val viewModel: TradingViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                TradingScreen(
                    uiState = uiState,
                    onIntervalSelected = viewModel::onIntervalSelected,
                    onOrderTypeChanged = viewModel::onOrderTypeChanged,
                    onAmountInputChanged = viewModel::onAmountInputChanged,
                    onToggleUnit = viewModel::toggleAmountUnit,
                    onPercentageSelected = viewModel::onPercentageSelected,
                    onExecuteOrder = viewModel::executeOrder,
                    onResetAccount = viewModel::resetAccount,
                    onClearFeedback = viewModel::clearFeedbackMessage
                )
            }
        }
    }
}