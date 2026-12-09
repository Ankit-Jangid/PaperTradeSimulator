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
import java.math.BigDecimal

class FakeTradingDao : TradingDao {
    var wallet: UserWalletEntity = UserWalletEntity(id = 1, usdBalance = BigDecimal("10000.00"), btcBalance = BigDecimal("0.00000000"))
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
    override suspend fun executeTrade(newUsdBalance: BigDecimal, newBtcBalance: BigDecimal, trade: TradeEntity) {
        wallet = UserWalletEntity(id = 1, usdBalance = newUsdBalance, btcBalance = newBtcBalance)
        trades.add(0, trade)
    }
    override suspend fun resetAccount(initialUsd: BigDecimal) {
        trades.clear()
        wallet = UserWalletEntity(id = 1, usdBalance = initialUsd, btcBalance = BigDecimal.ZERO)
    }
}

class TradingRepositoryTest {

    @Test
    fun `executeMarketOrder BUY updates wallet and records trade when balance is sufficient`() = runBlocking {
        val fakeDao = FakeTradingDao()
        val repository = TradingRepositoryImpl(fakeDao)

        val price = BigDecimal("100000.00")
        val btcAmount = BigDecimal("0.05000000")

        val result = repository.executeMarketOrder(TradeType.BUY, btcAmount, price)

        assertTrue(result is TradeResult.Success)
        val success = result as TradeResult.Success
        assertEquals(TradeType.BUY, success.order.type)
        assertEquals(0, BigDecimal("0.05000000").compareTo(success.order.btcAmount))
        assertEquals(0, BigDecimal("5000.00").compareTo(success.order.totalUsdValue))

        assertEquals(0, BigDecimal("5000.00").compareTo(fakeDao.wallet.usdBalance))
        assertEquals(0, BigDecimal("0.05000000").compareTo(fakeDao.wallet.btcBalance))
        assertEquals(1, fakeDao.trades.size)
    }

    @Test
    fun `executeMarketOrder BUY fails when USD balance is insufficient`() = runBlocking {
        val fakeDao = FakeTradingDao()
        val repository = TradingRepositoryImpl(fakeDao)

        val price = BigDecimal("100000.00")
        val btcAmount = BigDecimal("0.20000000")

        val result = repository.executeMarketOrder(TradeType.BUY, btcAmount, price)

        assertTrue(result is TradeResult.Error)
        assertEquals(0, BigDecimal("10000.00").compareTo(fakeDao.wallet.usdBalance))
        assertEquals(0, BigDecimal("0.00000000").compareTo(fakeDao.wallet.btcBalance))
        assertEquals(0, fakeDao.trades.size)
    }

    @Test
    fun `executeMarketOrder SELL updates wallet when BTC balance is sufficient`() = runBlocking {
        val fakeDao = FakeTradingDao().apply {
            wallet = UserWalletEntity(id = 1, usdBalance = BigDecimal("5000.00"), btcBalance = BigDecimal("0.10000000"))
        }
        val repository = TradingRepositoryImpl(fakeDao)

        val price = BigDecimal("100000.00")
        val btcAmount = BigDecimal("0.05000000")

        val result = repository.executeMarketOrder(TradeType.SELL, btcAmount, price)

        assertTrue(result is TradeResult.Success)
        assertEquals(0, BigDecimal("10000.00").compareTo(fakeDao.wallet.usdBalance))
        assertEquals(0, BigDecimal("0.05000000").compareTo(fakeDao.wallet.btcBalance))
        assertEquals(1, fakeDao.trades.size)
    }

    @Test
    fun `executeMarketOrder SELL fails when BTC balance is insufficient`() = runBlocking {
        val fakeDao = FakeTradingDao().apply {
            wallet = UserWalletEntity(id = 1, usdBalance = BigDecimal("5000.00"), btcBalance = BigDecimal("0.02000000"))
        }
        val repository = TradingRepositoryImpl(fakeDao)

        val price = BigDecimal("100000.00")
        val btcAmount = BigDecimal("0.05000000")

        val result = repository.executeMarketOrder(TradeType.SELL, btcAmount, price)

        assertTrue(result is TradeResult.Error)
        assertEquals(0, BigDecimal("5000.00").compareTo(fakeDao.wallet.usdBalance))
        assertEquals(0, BigDecimal("0.02000000").compareTo(fakeDao.wallet.btcBalance))
    }

    @Test
    fun `resetAccount restores initial balances and clears trades`() = runBlocking {
        val fakeDao = FakeTradingDao().apply {
            wallet = UserWalletEntity(id = 1, usdBalance = BigDecimal("2000.00"), btcBalance = BigDecimal("0.50000000"))
            trades.add(TradeEntity(type = "BUY", btcAmount = BigDecimal("0.50000000"), usdPrice = BigDecimal("50000.00"), totalUsdValue = BigDecimal("25000.00")))
        }
        val repository = TradingRepositoryImpl(fakeDao)

        repository.resetAccount()

        assertEquals(0, BigDecimal("10000.00").compareTo(fakeDao.wallet.usdBalance))
        assertEquals(0, BigDecimal("0.00000000").compareTo(fakeDao.wallet.btcBalance))
        assertEquals(0, fakeDao.trades.size)
    }
}