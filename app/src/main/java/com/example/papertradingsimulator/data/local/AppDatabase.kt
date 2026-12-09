package com.example.papertradingsimulator.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.papertradingsimulator.data.local.dao.TradingDao
import com.example.papertradingsimulator.data.local.entity.TradeEntity
import com.example.papertradingsimulator.data.local.entity.UserWalletEntity

@Database(
    entities = [UserWalletEntity::class, TradeEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tradingDao(): TradingDao
}