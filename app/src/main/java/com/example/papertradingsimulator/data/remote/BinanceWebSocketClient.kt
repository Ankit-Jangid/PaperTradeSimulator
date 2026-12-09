package com.example.papertradingsimulator.data.remote

import android.util.Log
import com.example.papertradingsimulator.data.remote.model.KlineStreamDto
import com.example.papertradingsimulator.data.remote.model.StreamMessageDto
import com.example.papertradingsimulator.data.remote.model.TickerWsDto
import com.example.papertradingsimulator.domain.model.CandleStick
import com.example.papertradingsimulator.domain.model.ConnectionStatus
import com.example.papertradingsimulator.domain.model.LiveTicker
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

private fun String?.toBigDecimalOrZero(): BigDecimal {
    if (this.isNullOrBlank()) return BigDecimal.ZERO
    return try {
        BigDecimal(this)
    } catch (e: Exception) {
        BigDecimal.ZERO
    }
}

@Singleton
class BinanceWebSocketClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val gson: Gson
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.OFFLINE)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    // Non-blocking SharedFlows with buffer overflow drop to prevent coroutine allocation churn on high-frequency market ticks
    private val _tickerFlow = MutableSharedFlow<LiveTicker>(
        replay = 1,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val tickerFlow: SharedFlow<LiveTicker> = _tickerFlow.asSharedFlow()

    private val _klineFlow = MutableSharedFlow<CandleStick>(
        replay = 1,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val klineFlow: SharedFlow<CandleStick> = _klineFlow.asSharedFlow()

    private var webSocket: WebSocket? = null
    private var isManualClose = false
    private var currentInterval = "1d"
    private var reconnectAttempt = 0
    private var reconnectJob: Job? = null

    fun connect(interval: String = "1d") {
        currentInterval = interval
        isManualClose = false
        reconnectJob?.cancel()
        reconnectJob = null
        closeWebSocket()

        _connectionStatus.value = if (reconnectAttempt > 0) ConnectionStatus.RECONNECTING else ConnectionStatus.CONNECTING
        val url = "wss://stream.binance.com:9443/stream?streams=btcusdt@ticker/btcusdt@kline_$interval"
        val request = Request.Builder().url(url).build()

        val newWebSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (this@BinanceWebSocketClient.webSocket != webSocket) return
                Log.d("BinanceWS", "WebSocket Connected")
                reconnectAttempt = 0
                reconnectJob?.cancel()
                reconnectJob = null
                _connectionStatus.value = ConnectionStatus.CONNECTED
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (this@BinanceWebSocketClient.webSocket != webSocket) return
                handleMessage(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (this@BinanceWebSocketClient.webSocket != webSocket) return
                Log.e("BinanceWS", "WebSocket Error", t)
                _connectionStatus.value = ConnectionStatus.OFFLINE
                scheduleReconnect(webSocket)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (this@BinanceWebSocketClient.webSocket != webSocket) return
                Log.d("BinanceWS", "WebSocket Closed: $reason")
                if (!isManualClose) {
                    _connectionStatus.value = ConnectionStatus.OFFLINE
                    scheduleReconnect(webSocket)
                }
            }
        })
        webSocket = newWebSocket
    }

    private fun handleMessage(json: String) {
        try {
            val message = gson.fromJson(json, StreamMessageDto::class.java)
            val stream = message.stream ?: return
            val data = message.data ?: return

            if (stream.endsWith("@ticker")) {
                val tickerDto = gson.fromJson(data, TickerWsDto::class.java)
                val ticker = LiveTicker(
                    symbol = "BTC/USD",
                    lastPrice = tickerDto.lastPrice.toBigDecimalOrZero(),
                    priceChange = tickerDto.priceChange.toBigDecimalOrZero(),
                    priceChangePercent = tickerDto.priceChangePercent.toBigDecimalOrZero(),
                    highPrice = tickerDto.highPrice.toBigDecimalOrZero(),
                    lowPrice = tickerDto.lowPrice.toBigDecimalOrZero(),
                    volume = tickerDto.volume.toBigDecimalOrZero(),
                    timestamp = tickerDto.eventTime ?: System.currentTimeMillis()
                )
                _tickerFlow.tryEmit(ticker)
            } else if (stream.contains("@kline_")) {
                val klineDto = gson.fromJson(data, KlineStreamDto::class.java)
                val k = klineDto.kline ?: return
                val candle = CandleStick(
                    openTime = k.startTime,
                    open = k.open.toBigDecimalOrZero(),
                    high = k.high.toBigDecimalOrZero(),
                    low = k.low.toBigDecimalOrZero(),
                    close = k.close.toBigDecimalOrZero(),
                    volume = k.volume.toBigDecimalOrZero(),
                    closeTime = k.endTime,
                    isClosed = k.isClosed
                )
                _klineFlow.tryEmit(candle)
            }
        } catch (e: Exception) {
            Log.e("BinanceWS", "Failed to parse message", e)
        }
    }

    // Manages single reconnect coroutine with exponential backoff (1s to 30s max cap)
    private fun scheduleReconnect(failedWs: WebSocket) {
        // Ignore callbacks from superseded or closed WebSocket instances
        if (isManualClose || webSocket != failedWs) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            _connectionStatus.value = ConnectionStatus.OFFLINE
            reconnectAttempt++
            val delayMillis = (1000L * (1 shl (reconnectAttempt.coerceAtMost(5)))).coerceAtMost(30000L)
            Log.d("BinanceWS", "Attempting reconnect in ${delayMillis}ms (attempt $reconnectAttempt)")
            delay(delayMillis)
            if (!isManualClose && webSocket == failedWs) {
                _connectionStatus.value = ConnectionStatus.RECONNECTING
                connect(currentInterval)
            }
        }
    }

    fun disconnect() {
        isManualClose = true
        reconnectJob?.cancel()
        reconnectJob = null
        closeWebSocket()
        _connectionStatus.value = ConnectionStatus.OFFLINE
    }

    private fun closeWebSocket() {
        webSocket?.close(1000, "Normal Closure")
        webSocket = null
    }
}