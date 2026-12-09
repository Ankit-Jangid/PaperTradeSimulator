package com.example.papertradingsimulator.domain.model

import java.math.BigDecimal

enum class TradeType {
    BUY, SELL
}

data class TradeOrder(
    val id: Long = 0,
    val type: TradeType,
    val btcAmount: BigDecimal,
    val usdPrice: BigDecimal,
    val totalUsdValue: BigDecimal,
    val timestamp: Long = System.currentTimeMillis()
)