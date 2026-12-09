package com.example.papertradingsimulator.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.papertradingsimulator.domain.model.ConnectionStatus
import com.example.papertradingsimulator.domain.model.TradeType
import com.example.papertradingsimulator.domain.repository.MarketRepository
import com.example.papertradingsimulator.domain.repository.TradeResult
import com.example.papertradingsimulator.domain.repository.TradingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TradingViewModel @Inject constructor(
    private val marketRepository: MarketRepository,
    private val tradingRepository: TradingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TradingUiState())
    val uiState: StateFlow<TradingUiState> = _uiState.asStateFlow()

    private var fetchCandlesJob: Job? = null

    init {
        observeConnectionStatus()
        observeLiveTicker()
        observeLiveCandles()
        observeWallet()
        observeTrades()
        loadHistoricalCandles("1d")
        marketRepository.connectWebSocket("1d")
    }

    private fun observeConnectionStatus() {
        viewModelScope.launch {
            marketRepository.getConnectionStatus().collect { status ->
                _uiState.update { it.copy(connectionStatus = status) }
                if (status == ConnectionStatus.CONNECTED && _uiState.value.historicalCandles.isEmpty()) {
                    loadHistoricalCandles(_uiState.value.selectedInterval)
                }
            }
        }
    }

    private fun observeLiveTicker() {
        viewModelScope.launch {
            marketRepository.getLiveTickerFlow().collect { ticker ->
                _uiState.update { it.copy(ticker = ticker) }
            }
        }
    }

    private fun observeLiveCandles() {
        viewModelScope.launch {
            marketRepository.getLiveCandleFlow().collect { candle ->
                _uiState.update { it.copy(activeCandle = candle) }
            }
        }
    }

    private fun observeWallet() {
        viewModelScope.launch {
            tradingRepository.getWalletFlow().collect { wallet ->
                _uiState.update { it.copy(wallet = wallet) }
            }
        }
    }

    private fun observeTrades() {
        viewModelScope.launch {
            tradingRepository.getTradesFlow().collect { trades ->
                _uiState.update { it.copy(trades = trades) }
            }
        }
    }

    fun onIntervalSelected(interval: String) {
        if (_uiState.value.selectedInterval == interval) return
        _uiState.update { it.copy(selectedInterval = interval, isLoadingChart = true) }
        loadHistoricalCandles(interval)
        marketRepository.connectWebSocket(interval)
    }

    private fun loadHistoricalCandles(interval: String) {
        fetchCandlesJob?.cancel()
        fetchCandlesJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingChart = true, chartErrorMessage = null) }
            val result = marketRepository.getHistoricalCandles(interval = interval, limit = 100)
            result.onSuccess { candles ->
                _uiState.update { it.copy(historicalCandles = candles, isLoadingChart = false) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoadingChart = false,
                        chartErrorMessage = error.message ?: "Failed to load chart data"
                    )
                }
            }
        }
    }

    fun onOrderTypeChanged(type: TradeType) {
        _uiState.update { it.copy(orderType = type, amountInput = "") }
    }

    fun onAmountInputChanged(input: String) {
        // Filter input to allow digits and at most one decimal point
        val sanitized = input.filter { it.isDigit() || it == '.' }
        if (sanitized.count { it == '.' } > 1) return
        _uiState.update { it.copy(amountInput = sanitized) }
    }

    fun toggleAmountUnit() {
        _uiState.update { it.copy(isAmountInBtc = !it.isAmountInBtc, amountInput = "") }
    }

    fun onPercentageSelected(percentage: Int) {
        val state = _uiState.value
        val currentPrice = state.ticker.lastPrice
        if (currentPrice <= 0.0) return

        val factor = percentage / 100.0

        if (state.orderType == TradeType.BUY) {
            val maxUsd = state.wallet.usdBalance * factor
            if (state.isAmountInBtc) {
                val btcAmount = maxUsd / currentPrice
                _uiState.update { it.copy(amountInput = "%.6f".format(btcAmount)) }
            } else {
                _uiState.update { it.copy(amountInput = "%.2f".format(maxUsd)) }
            }
        } else {
            val maxBtc = state.wallet.btcBalance * factor
            if (state.isAmountInBtc) {
                _uiState.update { it.copy(amountInput = "%.6f".format(maxBtc)) }
            } else {
                val usdAmount = maxBtc * currentPrice
                _uiState.update { it.copy(amountInput = "%.2f".format(usdAmount)) }
            }
        }
    }

    fun executeOrder() {
        val state = _uiState.value
        val inputVal = state.amountInput.toDoubleOrNull()
        if (inputVal == null || inputVal <= 0.0) {
            _uiState.update {
                it.copy(
                    userFeedbackMessage = "Please enter a valid non-zero amount",
                    isSuccessFeedback = false
                )
            }
            return
        }

        val price = state.ticker.lastPrice
        if (price <= 0.0) {
            _uiState.update {
                it.copy(
                    userFeedbackMessage = "Cannot trade: Live price not available yet",
                    isSuccessFeedback = false
                )
            }
            return
        }

        val btcAmount = if (state.isAmountInBtc) inputVal else inputVal / price

        viewModelScope.launch {
            _uiState.update { it.copy(isExecutingOrder = true) }
            val result = tradingRepository.executeMarketOrder(
                type = state.orderType,
                btcAmount = btcAmount,
                currentPrice = price
            )
            _uiState.update { it.copy(isExecutingOrder = false) }

            when (result) {
                is TradeResult.Success -> {
                    val actionStr = if (result.order.type == TradeType.BUY) "Bought" else "Sold"
                    _uiState.update {
                        it.copy(
                            amountInput = "",
                            userFeedbackMessage = "Successfully %s %.6f BTC @ $%.2f ($%.2f)".format(
                                actionStr,
                                result.order.btcAmount,
                                result.order.usdPrice,
                                result.order.totalUsdValue
                            ),
                            isSuccessFeedback = true
                        )
                    }
                }
                is TradeResult.Error -> {
                    _uiState.update {
                        it.copy(
                            userFeedbackMessage = result.message,
                            isSuccessFeedback = false
                        )
                    }
                }
            }
        }
    }

    fun resetAccount() {
        viewModelScope.launch {
            tradingRepository.resetAccount()
            _uiState.update {
                it.copy(
                    userFeedbackMessage = "Portfolio reset to initial $10,000 USD",
                    isSuccessFeedback = true,
                    amountInput = ""
                )
            }
        }
    }

    fun clearFeedbackMessage() {
        _uiState.update { it.copy(userFeedbackMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        marketRepository.disconnectWebSocket()
    }
}