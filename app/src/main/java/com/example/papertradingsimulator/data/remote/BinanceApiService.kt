package com.example.papertradingsimulator.data.remote

import com.google.gson.JsonArray
import retrofit2.http.GET
import retrofit2.http.Query

interface BinanceApiService {
    @GET("api/v3/klines")
    suspend fun getKlines(
        @Query("symbol") symbol: String = "BTCUSDT",
        @Query("interval") interval: String = "1d",
        @Query("limit") limit: Int = 100
    ): List<JsonArray>
}