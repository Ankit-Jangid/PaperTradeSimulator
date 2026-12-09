package com.example.papertradingsimulator.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.papertradingsimulator.data.local.dao.TradingDao
import com.example.papertradingsimulator.data.local.entity.TradeEntity
import com.example.papertradingsimulator.data.local.entity.UserWalletEntity

@Database(
    entities = [UserWalletEntity::class, TradeEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tradingDao(): TradingDao
}