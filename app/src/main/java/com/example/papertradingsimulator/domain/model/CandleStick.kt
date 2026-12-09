package com.example.papertradingsimulator.domain.model

import java.math.BigDecimal

data class CandleStick(
    val openTime: Long,
    val open: BigDecimal,
    val high: BigDecimal,
    val low: BigDecimal,
    val close: BigDecimal,
    val volume: BigDecimal,
    val closeTime: Long,
    val isClosed: Boolean = true
)