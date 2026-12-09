package com.example.papertradingsimulator

import com.example.papertradingsimulator.data.local.dao.TradingDao
import com.example.papertradingsimulator.data.local.entity.TradeEntity
import com.example.papertradingsimulator.data.local.entity.UserWalletEntity
import com.example.papertradingsimulator.data.repository.TradingRepositoryImpl
import com.example.papertradingsimulator.domain.model.TradeType
import com.example.papertradingsimulator.domain.repository.TradeResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeTradingDao : TradingDao {
    var wallet: UserWalletEntity = UserWalletEntity(id = 1, usdBalance = 10000.0, btcBalance = 0.0)
    val trades = mutableListOf<TradeEntity>()

    override fun getWalletFlow(): Flow<UserWalletEntity?> = flowOf(wallet)
    override suspend fun getWalletDirect(): UserWalletEntity? = wallet
    override suspend fun updateWallet(wallet: UserWalletEntity) {
        this.wallet = wallet
    }
    override fun getTradesFlow(): Flow<List<TradeEntity>> = flowOf(trades)
    override suspend fun insertTrade(trade: TradeEntity) {
        trades.add(0, trade)
    }
    override suspend fun deleteAllTrades() {
        trades.clear()
    }
    override suspend fun executeTrade(newUsdBalance: Double, newBtcBalance: Double, trade: TradeEntity) {
        wallet = UserWalletEntity(id = 1, usdBalance = newUsdBalance, btcBalance = newBtcBalance)
        trades.add(0, trade)
    }
    override suspend fun resetAccount(initialUsd: Double) {
        trades.clear()
        wallet = UserWalletEntity(id = 1, usdBalance = initialUsd, btcBalance = 0.0)
    }
}

class TradingRepositoryTest {

    @Test
    fun `executeMarketOrder BUY updates wallet and records trade when balance is sufficient`() = runBlocking {
        val fakeDao = FakeTradingDao()
        val repository = TradingRepositoryImpl(fakeDao)

        val price = 100000.0
        val btcAmount = 0.05

        val result = repository.executeMarketOrder(TradeType.BUY, btcAmount, price)

        assertTrue(result is TradeResult.Success)
        val success = result as TradeResult.Success
        assertEquals(TradeType.BUY, success.order.type)
        assertEquals(0.05, success.order.btcAmount, 0.000001)
        assertEquals(5000.0, success.order.totalUsdValue, 0.01)

        assertEquals(5000.0, fakeDao.wallet.usdBalance, 0.01)
        assertEquals(0.05, fakeDao.wallet.btcBalance, 0.000001)
        assertEquals(1, fakeDao.trades.size)
    }

    @Test
    fun `executeMarketOrder BUY fails when USD balance is insufficient`() = runBlocking {
        val fakeDao = FakeTradingDao()
        val repository = TradingRepositoryImpl(fakeDao)

        val price = 100000.0
        val btcAmount = 0.2

        val result = repository.executeMarketOrder(TradeType.BUY, btcAmount, price)

        assertTrue(result is TradeResult.Error)
        assertEquals(10000.0, fakeDao.wallet.usdBalance, 0.01)
        assertEquals(0.0, fakeDao.wallet.btcBalance, 0.000001)
        assertEquals(0, fakeDao.trades.size)
    }

    @Test
    fun `executeMarketOrder SELL updates wallet when BTC balance is sufficient`() = runBlocking {
        val fakeDao = FakeTradingDao().apply {
            wallet = UserWalletEntity(id = 1, usdBalance = 5000.0, btcBalance = 0.1)
        }
        val repository = TradingRepositoryImpl(fakeDao)

        val price = 100000.0
        val btcAmount = 0.05

        val result = repository.executeMarketOrder(TradeType.SELL, btcAmount, price)

        assertTrue(result is TradeResult.Success)
        assertEquals(10000.0, fakeDao.wallet.usdBalance, 0.01)
        assertEquals(0.05, fakeDao.wallet.btcBalance, 0.000001)
        assertEquals(1, fakeDao.trades.size)
    }

    @Test
    fun `executeMarketOrder SELL fails when BTC balance is insufficient`() = runBlocking {
        val fakeDao = FakeTradingDao().apply {
            wallet = UserWalletEntity(id = 1, usdBalance = 5000.0, btcBalance = 0.02)
        }
        val repository = TradingRepositoryImpl(fakeDao)

        val price = 100000.0
        val btcAmount = 0.05

        val result = repository.executeMarketOrder(TradeType.SELL, btcAmount, price)

        assertTrue(result is TradeResult.Error)
        assertEquals(5000.0, fakeDao.wallet.usdBalance, 0.01)
        assertEquals(0.02, fakeDao.wallet.btcBalance, 0.000001)
    }

    @Test
    fun `resetAccount restores initial balances and clears trades`() = runBlocking {
        val fakeDao = FakeTradingDao().apply {
            wallet = UserWalletEntity(id = 1, usdBalance = 2000.0, btcBalance = 0.5)
            trades.add(TradeEntity(type = "BUY", btcAmount = 0.5, usdPrice = 50000.0, totalUsdValue = 25000.0))
        }
        val repository = TradingRepositoryImpl(fakeDao)

        repository.resetAccount()

        assertEquals(10000.0, fakeDao.wallet.usdBalance, 0.01)
        assertEquals(0.0, fakeDao.wallet.btcBalance, 0.000001)
        assertEquals(0, fakeDao.trades.size)
    }
}