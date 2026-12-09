package com.example.papertradingsimulator.domain.model

enum class TradeType {
    BUY, SELL
}

//todo: replace Double with either BigDecimal or some other data type with larger decimal place.
data class TradeOrder(
    val id: Long = 0,
    val type: TradeType,
    val btcAmount: Double,
    val usdPrice: Double,
    val totalUsdValue: Double,
    val timestamp: Long = System.currentTimeMillis()
)