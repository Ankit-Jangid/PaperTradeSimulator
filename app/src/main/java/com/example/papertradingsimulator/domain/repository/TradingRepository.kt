package com.example.papertradingsimulator.domain.repository

import com.example.papertradingsimulator.data.local.entity.UserWalletEntity
import com.example.papertradingsimulator.domain.model.TradeOrder
import com.example.papertradingsimulator.domain.model.TradeType
import kotlinx.coroutines.flow.Flow

sealed class TradeResult {
    data class Success(val order: TradeOrder) : TradeResult()
    data class Error(val message: String) : TradeResult()
}

interface TradingRepository {
    fun getWalletFlow(): Flow<UserWalletEntity>
    fun getTradesFlow(): Flow<List<TradeOrder>>
    suspend fun executeMarketOrder(type: TradeType, btcAmount: Double, currentPrice: Double): TradeResult
    suspend fun resetAccount()
}