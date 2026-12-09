package com.example.papertradingsimulator.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.papertradingsimulator.R
import com.example.papertradingsimulator.domain.model.TradeType
import com.example.papertradingsimulator.ui.TradingUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradingScreen(
    uiState: TradingUiState,
    onIntervalSelected: (String) -> Unit,
    onOrderTypeChanged: (TradeType) -> Unit,
    onAmountInputChanged: (String) -> Unit,
    onToggleUnit: () -> Unit,
    onPercentageSelected: (Int) -> Unit,
    onExecuteOrder: () -> Unit,
    onResetAccount: () -> Unit,
    onClearFeedback: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Display user feedback messages in snackbar
    uiState.userFeedbackMessage?.let { msg ->
        LaunchedEffect(msg) {
            snackbarHostState.showSnackbar(msg)
            onClearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Item 1: Live Market Header
            item {
                MarketHeader(
                    ticker = uiState.ticker,
                    connectionStatus = uiState.connectionStatus
                )
            }

            // Item 2: Candlestick Chart
            item {
                CandlestickChart(
                    candles = uiState.displayedCandles,
                    selectedInterval = uiState.selectedInterval,
                    isLoading = uiState.isLoadingChart,
                    errorMessage = uiState.chartErrorMessage,
                    onIntervalSelected = onIntervalSelected
                )
            }

            // Item 3: Portfolio Overview Dashboard
            item {
                PortfolioDashboard(
                    wallet = uiState.wallet,
                    totalPortfolioUsd = uiState.totalPortfolioUsd,
                    pnlUsd = uiState.portfolioPnLUsd,
                    pnlPercent = uiState.portfolioPnLPercent,
                    currentBtcPrice = uiState.ticker.lastPrice,
                    onResetAccount = onResetAccount
                )
            }

            // Item 4: Market Order Execution Panel
            item {
                OrderPanel(
                    orderType = uiState.orderType,
                    amountInput = uiState.amountInput,
                    isAmountInBtc = uiState.isAmountInBtc,
                    currentPrice = uiState.ticker.lastPrice,
                    wallet = uiState.wallet,
                    isExecuting = uiState.isExecutingOrder,
                    onOrderTypeChanged = onOrderTypeChanged,
                    onAmountInputChanged = onAmountInputChanged,
                    onToggleUnit = onToggleUnit,
                    onPercentageSelected = onPercentageSelected,
                    onExecuteOrder = onExecuteOrder
                )
            }

            // Item 5: Trade Ledger / Past Order History
            item {
                TradeHistoryLedger(
                    trades = uiState.trades
                )
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}