package com.example.papertradingsimulator.domain.model

enum class TradeType {
    BUY, SELL
}

data class TradeOrder(
    val id: Long = 0,
    val type: TradeType,
    val btcAmount: Double,
    val usdPrice: Double,
    val totalUsdValue: Double,
    val timestamp: Long = System.currentTimeMillis()
)