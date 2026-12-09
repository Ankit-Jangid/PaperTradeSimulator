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
import java.math.BigDecimal
import java.math.RoundingMode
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
    }

    // Lifecycle callback invoked when Activity reaches ON_START (Zero background data/battery waste)
    fun onAppForegrounded() {
        marketRepository.connectWebSocket(_uiState.value.selectedInterval)
        if (_uiState.value.historicalCandles.isEmpty()) {
            loadHistoricalCandles(_uiState.value.selectedInterval)
        }
    }

    // Lifecycle callback invoked when Activity reaches ON_STOP
    fun onAppBackgrounded() {
        marketRepository.disconnectWebSocket()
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
        // Reset activeCandle to null so previous timeframe candles do not bleed into the new chart view
        _uiState.update {
            it.copy(
                selectedInterval = interval,
                isLoadingChart = true,
                activeCandle = null
            )
        }
        loadHistoricalCandles(interval)
        marketRepository.connectWebSocket(interval)
    }

    private fun loadHistoricalCandles(interval: String) {
        // Cancel previous in-flight historical request to prevent out-of-order state updates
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
        if (currentPrice.compareTo(BigDecimal.ZERO) <= 0) return

        val factor = BigDecimal(percentage).divide(BigDecimal("100"), 4, RoundingMode.HALF_UP)

        if (state.orderType == TradeType.BUY) {
            val maxUsd = state.wallet.usdBalance.multiply(factor)
            if (state.isAmountInBtc) {
                val btcAmount = maxUsd.divide(currentPrice, 8, RoundingMode.HALF_UP)
                _uiState.update { it.copy(amountInput = btcAmount.stripTrailingZeros().toPlainString()) }
            } else {
                _uiState.update { it.copy(amountInput = maxUsd.setScale(2, RoundingMode.HALF_UP).toPlainString()) }
            }
        } else {
            val maxBtc = state.wallet.btcBalance.multiply(factor)
            if (state.isAmountInBtc) {
                _uiState.update { it.copy(amountInput = maxBtc.setScale(8, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()) }
            } else {
                val usdAmount = maxBtc.multiply(currentPrice).setScale(2, RoundingMode.HALF_UP)
                _uiState.update { it.copy(amountInput = usdAmount.toPlainString()) }
            }
        }
    }

    fun executeOrder() {
        val state = _uiState.value
        if (state.isExecutingOrder) return

        val inputVal = try { BigDecimal(state.amountInput) } catch (e: Exception) { null }
        if (inputVal == null || inputVal.compareTo(BigDecimal.ZERO) <= 0) {
            _uiState.update {
                it.copy(
                    userFeedbackMessage = "Please enter a valid non-zero amount",
                    isSuccessFeedback = false
                )
            }
            return
        }

        val price = state.ticker.lastPrice
        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            _uiState.update {
                it.copy(
                    userFeedbackMessage = "Cannot trade: Live price not available yet",
                    isSuccessFeedback = false
                )
            }
            return
        }

        // Stale price check (reject if price timestamp is older than 60s)
        if (System.currentTimeMillis() - state.ticker.timestamp > 60_000L) {
            _uiState.update {
                it.copy(
                    userFeedbackMessage = "Cannot trade: Live price is stale. Waiting for market feed...",
                    isSuccessFeedback = false
                )
            }
            return
        }

        val btcAmount = if (state.isAmountInBtc) {
            // Handle 100% sell boundary precision
            if (state.orderType == TradeType.SELL && inputVal.compareTo(state.wallet.btcBalance) == 0) {
                state.wallet.btcBalance
            } else {
                inputVal
            }
        } else {
            inputVal.divide(price, 8, RoundingMode.HALF_UP)
        }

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
                            userFeedbackMessage = "Successfully %s %s BTC @ $%s ($%s)".format(
                                actionStr,
                                result.order.btcAmount.setScale(6, RoundingMode.HALF_UP).toPlainString(),
                                result.order.usdPrice.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                                result.order.totalUsdValue.setScale(2, RoundingMode.HALF_UP).toPlainString()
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
        if (_uiState.value.isExecutingOrder) return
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