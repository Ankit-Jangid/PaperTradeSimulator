package com.example.papertradingsimulator.data.remote.model

import com.google.gson.annotations.SerializedName

data class StreamMessageDto(
    @SerializedName("stream") val stream: String?,
    @SerializedName("data") val data: com.google.gson.JsonElement?
)

data class TickerWsDto(
    @SerializedName("e") val eventType: String?,
    @SerializedName("E") val eventTime: Long?,
    @SerializedName("s") val symbol: String?,
    @SerializedName("p") val priceChange: String?,
    @SerializedName("P") val priceChangePercent: String?,
    @SerializedName("c") val lastPrice: String?,
    @SerializedName("h") val highPrice: String?,
    @SerializedName("l") val lowPrice: String?,
    @SerializedName("v") val volume: String?
)

data class KlineStreamDto(
    @SerializedName("e") val eventType: String?,
    @SerializedName("E") val eventTime: Long?,
    @SerializedName("s") val symbol: String?,
    @SerializedName("k") val kline: KlineWsDto?
)

data class KlineWsDto(
    @SerializedName("t") val startTime: Long,
    @SerializedName("T") val endTime: Long,
    @SerializedName("s") val symbol: String,
    @SerializedName("i") val interval: String,
    @SerializedName("o") val open: String,
    @SerializedName("c") val close: String,
    @SerializedName("h") val high: String,
    @SerializedName("l") val low: String,
    @SerializedName("v") val volume: String,
    @SerializedName("x") val isClosed: Boolean
)