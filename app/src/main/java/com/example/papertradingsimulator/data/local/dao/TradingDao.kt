package com.example.papertradingsimulator.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.papertradingsimulator.data.local.entity.TradeEntity
import com.example.papertradingsimulator.data.local.entity.UserWalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TradingDao {
    @Query("SELECT * FROM user_wallet WHERE id = 1 LIMIT 1")
    fun getWalletFlow(): Flow<UserWalletEntity?>

    @Query("SELECT * FROM user_wallet WHERE id = 1 LIMIT 1")
    suspend fun getWalletDirect(): UserWalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateWallet(wallet: UserWalletEntity)

    @Query("SELECT * FROM trades ORDER BY timestamp DESC")
    fun getTradesFlow(): Flow<List<TradeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrade(trade: TradeEntity)

    @Query("DELETE FROM trades")
    suspend fun deleteAllTrades()

    @Transaction
    suspend fun executeTrade(
        newUsdBalance: Double,
        newBtcBalance: Double,
        trade: TradeEntity
    ) {
        updateWallet(UserWalletEntity(id = 1, usdBalance = newUsdBalance, btcBalance = newBtcBalance))
        insertTrade(trade)
    }

    @Transaction
    suspend fun resetAccount(initialUsd: Double = 10000.0) {
        deleteAllTrades()
        updateWallet(UserWalletEntity(id = 1, usdBalance = initialUsd, btcBalance = 0.0))
    }
}