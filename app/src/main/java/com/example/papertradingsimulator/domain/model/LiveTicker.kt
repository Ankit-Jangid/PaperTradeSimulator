package com.example.papertradingsimulator.domain.model

data class LiveTicker(
    val symbol: String = "BTC/USD",
    val lastPrice: Double = 0.0,
    val priceChange: Double = 0.0,
    val priceChangePercent: Double = 0.0,
    val highPrice: Double = 0.0,
    val lowPrice: Double = 0.0,
    val volume: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis()
)