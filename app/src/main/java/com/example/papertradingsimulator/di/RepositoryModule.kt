package com.example.papertradingsimulator.di

import com.example.papertradingsimulator.data.repository.MarketRepositoryImpl
import com.example.papertradingsimulator.data.repository.TradingRepositoryImpl
import com.example.papertradingsimulator.domain.repository.MarketRepository
import com.example.papertradingsimulator.domain.repository.TradingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMarketRepository(
        marketRepositoryImpl: MarketRepositoryImpl
    ): MarketRepository

    @Binds
    @Singleton
    abstract fun bindTradingRepository(
        tradingRepositoryImpl: TradingRepositoryImpl
    ): TradingRepository
}