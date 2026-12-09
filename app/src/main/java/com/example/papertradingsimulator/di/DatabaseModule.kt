package com.example.papertradingsimulator.di

import android.content.Context
import androidx.room.Room
import com.example.papertradingsimulator.data.local.AppDatabase
import com.example.papertradingsimulator.data.local.dao.TradingDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "paper_trading_db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    @Singleton
    fun provideTradingDao(database: AppDatabase): TradingDao {
        return database.tradingDao()
    }
}