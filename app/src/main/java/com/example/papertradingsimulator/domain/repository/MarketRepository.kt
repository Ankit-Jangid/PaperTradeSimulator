package com.example.papertradingsimulator.domain.repository

import com.example.papertradingsimulator.domain.model.CandleStick
import com.example.papertradingsimulator.domain.model.ConnectionStatus
import com.example.papertradingsimulator.domain.model.LiveTicker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface MarketRepository {
    fun getConnectionStatus(): StateFlow<ConnectionStatus>
    fun getLiveTickerFlow(): Flow<LiveTicker>
    fun getLiveCandleFlow(): Flow<CandleStick>
    suspend fun getHistoricalCandles(interval: String = "1d", limit: Int = 100): Result<List<CandleStick>>
    fun connectWebSocket(interval: String = "1d")
    fun disconnectWebSocket()
}