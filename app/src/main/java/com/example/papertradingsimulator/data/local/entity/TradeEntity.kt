package com.example.papertradingsimulator.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trades")
data class TradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "BUY" or "SELL"
    val btcAmount: Double,
    val usdPrice: Double,
    val totalUsdValue: Double,
    val timestamp: Long = System.currentTimeMillis()
)