package com.example.papertradingsimulator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
                val lifecycleOwner = LocalLifecycleOwner.current

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                            Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                            else -> {}
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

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