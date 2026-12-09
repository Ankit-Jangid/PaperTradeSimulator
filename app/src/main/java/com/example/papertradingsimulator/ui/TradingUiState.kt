package com.example.papertradingsimulator.ui

import com.example.papertradingsimulator.data.local.entity.UserWalletEntity
import com.example.papertradingsimulator.domain.model.CandleStick
import com.example.papertradingsimulator.domain.model.ConnectionStatus
import com.example.papertradingsimulator.domain.model.LiveTicker
import com.example.papertradingsimulator.domain.model.TradeOrder
import com.example.papertradingsimulator.domain.model.TradeType

data class TradingUiState(
    val connectionStatus: ConnectionStatus = ConnectionStatus.OFFLINE,
    val ticker: LiveTicker = LiveTicker(),
    val historicalCandles: List<CandleStick> = emptyList(),
    val activeCandle: CandleStick? = null,
    val selectedInterval: String = "1d",
    val isLoadingChart: Boolean = true,
    val chartErrorMessage: String? = null,
    val wallet: UserWalletEntity = UserWalletEntity(usdBalance = 10000.0, btcBalance = 0.0),
    val trades: List<TradeOrder> = emptyList(),
    val orderType: TradeType = TradeType.BUY,
    val amountInput: String = "",
    val isAmountInBtc: Boolean = true,
    val isExecutingOrder: Boolean = false,
    val userFeedbackMessage: String? = null,
    val isSuccessFeedback: Boolean = false
) {
    val totalPortfolioUsd: Double
        get() = wallet.usdBalance + (wallet.btcBalance * ticker.lastPrice)

    val portfolioPnLUsd: Double
        get() = totalPortfolioUsd - 10000.0

    val portfolioPnLPercent: Double
        get() = if (10000.0 > 0) (portfolioPnLUsd / 10000.0) * 100.0 else 0.0

    val displayedCandles: List<CandleStick>
        get() {
            if (activeCandle == null) return historicalCandles
            if (historicalCandles.isEmpty()) return listOf(activeCandle)

            val lastHist = historicalCandles.last()
            return if (activeCandle.openTime == lastHist.openTime) {
                historicalCandles.dropLast(1) + activeCandle
            } else if (activeCandle.openTime > lastHist.openTime) {
                historicalCandles + activeCandle
            } else {
                historicalCandles
            }
        }
}