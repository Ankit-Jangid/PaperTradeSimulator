package com.example.papertradingsimulator.domain.model

import java.math.BigDecimal

data class LiveTicker(
    val symbol: String = "BTC/USD",
    val lastPrice: BigDecimal = BigDecimal.ZERO,
    val priceChange: BigDecimal = BigDecimal.ZERO,
    val priceChangePercent: BigDecimal = BigDecimal.ZERO,
    val highPrice: BigDecimal = BigDecimal.ZERO,
    val lowPrice: BigDecimal = BigDecimal.ZERO,
    val volume: BigDecimal = BigDecimal.ZERO,
    val timestamp: Long = System.currentTimeMillis()
)