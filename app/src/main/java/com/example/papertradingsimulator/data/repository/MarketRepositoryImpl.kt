package com.example.papertradingsimulator.data.repository

import com.example.papertradingsimulator.data.remote.BinanceApiService
import com.example.papertradingsimulator.data.remote.BinanceWebSocketClient
import com.example.papertradingsimulator.domain.model.CandleStick
import com.example.papertradingsimulator.domain.model.ConnectionStatus
import com.example.papertradingsimulator.domain.model.LiveTicker
import com.example.papertradingsimulator.domain.repository.MarketRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import javax.inject.Inject

class MarketRepositoryImpl @Inject constructor(
    private val apiService: BinanceApiService,
    private val webSocketClient: BinanceWebSocketClient
) : MarketRepository {

    override fun getConnectionStatus(): StateFlow<ConnectionStatus> {
        return webSocketClient.connectionStatus
    }

    override fun getLiveTickerFlow(): Flow<LiveTicker> {
        return webSocketClient.tickerFlow
    }

    override fun getLiveCandleFlow(): Flow<CandleStick> {
        return webSocketClient.klineFlow
    }

    override suspend fun getHistoricalCandles(interval: String, limit: Int): Result<List<CandleStick>> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getKlines(symbol = "BTCUSDT", interval = interval, limit = limit)
                val candles = response.mapNotNull { array ->
                    try {
                        CandleStick(
                            openTime = array[0].asLong,
                            open = BigDecimal(array[1].asString),
                            high = BigDecimal(array[2].asString),
                            low = BigDecimal(array[3].asString),
                            close = BigDecimal(array[4].asString),
                            volume = BigDecimal(array[5].asString),
                            closeTime = array[6].asLong,
                            isClosed = true
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                Result.success(candles)
            } catch (e: Exception) {
                val userMsg = when (e) {
                    is java.net.UnknownHostException -> "No internet connection. Please check your network."
                    is java.net.SocketTimeoutException -> "Connection timed out. Retrying..."
                    else -> e.localizedMessage ?: "Failed to load chart data"
                }
                Result.failure(Exception(userMsg, e))
            }
        }
    }

    override fun connectWebSocket(interval: String) {
        webSocketClient.connect(interval)
    }

    override fun disconnectWebSocket() {
        webSocketClient.disconnect()
    }
}