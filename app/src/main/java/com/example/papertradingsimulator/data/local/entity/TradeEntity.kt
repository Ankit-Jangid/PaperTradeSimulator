package com.example.papertradingsimulator.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

@Entity(tableName = "trades")
data class TradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "BUY" or "SELL"
    val btcAmount: BigDecimal,
    val usdPrice: BigDecimal,
    val totalUsdValue: BigDecimal,
    val timestamp: Long = System.currentTimeMillis()
)