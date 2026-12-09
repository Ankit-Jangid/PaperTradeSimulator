package com.example.papertradingsimulator.ui

import com.example.papertradingsimulator.data.local.entity.UserWalletEntity
import com.example.papertradingsimulator.domain.model.CandleStick
import com.example.papertradingsimulator.domain.model.ConnectionStatus
import com.example.papertradingsimulator.domain.model.LiveTicker
import com.example.papertradingsimulator.domain.model.TradeOrder
import com.example.papertradingsimulator.domain.model.TradeType
import java.math.BigDecimal
import java.math.RoundingMode

data class TradingUiState(
    val connectionStatus: ConnectionStatus = ConnectionStatus.OFFLINE,
    val ticker: LiveTicker = LiveTicker(),
    val historicalCandles: List<CandleStick> = emptyList(),
    val activeCandle: CandleStick? = null,
    val selectedInterval: String = "1d",
    val isLoadingChart: Boolean = true,
    val chartErrorMessage: String? = null,
    val wallet: UserWalletEntity = UserWalletEntity(usdBalance = BigDecimal("10000.00"), btcBalance = BigDecimal("0.00000000")),
    val trades: List<TradeOrder> = emptyList(),
    val orderType: TradeType = TradeType.BUY,
    val amountInput: String = "",
    val isAmountInBtc: Boolean = true,
    val isExecutingOrder: Boolean = false,
    val userFeedbackMessage: String? = null,
    val isSuccessFeedback: Boolean = false
) {
    val totalPortfolioUsd: BigDecimal
        get() = wallet.usdBalance.add(wallet.btcBalance.multiply(ticker.lastPrice)).setScale(2, RoundingMode.HALF_UP)

    val portfolioPnLUsd: BigDecimal
        get() = totalPortfolioUsd.subtract(BigDecimal("10000.00")).setScale(2, RoundingMode.HALF_UP)

    val portfolioPnLPercent: BigDecimal
        get() {
            val initial = BigDecimal("10000.00")
            return if (initial.compareTo(BigDecimal.ZERO) > 0) {
                portfolioPnLUsd.multiply(BigDecimal("100")).divide(initial, 2, RoundingMode.HALF_UP)
            } else {
                BigDecimal.ZERO
            }
        }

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