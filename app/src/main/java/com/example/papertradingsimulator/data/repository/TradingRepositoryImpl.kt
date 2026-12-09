package com.example.papertradingsimulator.data.repository

import com.example.papertradingsimulator.data.local.dao.TradingDao
import com.example.papertradingsimulator.data.local.entity.TradeEntity
import com.example.papertradingsimulator.data.local.entity.UserWalletEntity
import com.example.papertradingsimulator.domain.model.TradeOrder
import com.example.papertradingsimulator.domain.model.TradeType
import com.example.papertradingsimulator.domain.repository.TradeResult
import com.example.papertradingsimulator.domain.repository.TradingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class TradingRepositoryImpl @Inject constructor(
    private val tradingDao: TradingDao
) : TradingRepository {

    override fun getWalletFlow(): Flow<UserWalletEntity> {
        return tradingDao.getWalletFlow().map { wallet ->
            wallet ?: UserWalletEntity(id = 1, usdBalance = 10000.0, btcBalance = 0.0)
        }
    }

    override fun getTradesFlow(): Flow<List<TradeOrder>> {
        return tradingDao.getTradesFlow().map { list ->
            list.map { entity ->
                TradeOrder(
                    id = entity.id,
                    type = if (entity.type == "BUY") TradeType.BUY else TradeType.SELL,
                    btcAmount = entity.btcAmount,
                    usdPrice = entity.usdPrice,
                    totalUsdValue = entity.totalUsdValue,
                    timestamp = entity.timestamp
                )
            }
        }
    }

    override suspend fun executeMarketOrder(
        type: TradeType,
        btcAmount: Double,
        currentPrice: Double
    ): TradeResult = withContext(Dispatchers.IO) {
        if (btcAmount <= 0.0) {
            return@withContext TradeResult.Error("Order amount must be greater than zero")
        }
        if (currentPrice <= 0.0) {
            return@withContext TradeResult.Error("Live price is not available")
        }

        val currentWallet = tradingDao.getWalletDirect()
            ?: UserWalletEntity(id = 1, usdBalance = 10000.0, btcBalance = 0.0)

        val totalUsdValue = btcAmount * currentPrice

        return@withContext when (type) {
            TradeType.BUY -> {
                if (currentWallet.usdBalance < totalUsdValue) {
                    TradeResult.Error("Insufficient USD balance (Need $%.2f, Have $%.2f)".format(totalUsdValue, currentWallet.usdBalance))
                } else {
                    val newUsd = currentWallet.usdBalance - totalUsdValue
                    val newBtc = currentWallet.btcBalance + btcAmount
                    val tradeEntity = TradeEntity(
                        type = "BUY",
                        btcAmount = btcAmount,
                        usdPrice = currentPrice,
                        totalUsdValue = totalUsdValue
                    )
                    tradingDao.executeTrade(newUsd, newBtc, tradeEntity)
                    TradeResult.Success(
                        TradeOrder(
                            type = TradeType.BUY,
                            btcAmount = btcAmount,
                            usdPrice = currentPrice,
                            totalUsdValue = totalUsdValue
                        )
                    )
                }
            }
            TradeType.SELL -> {
                if (currentWallet.btcBalance < btcAmount) {
                    TradeResult.Error("Insufficient BTC balance (Need %.6f BTC, Have %.6f BTC)".format(btcAmount, currentWallet.btcBalance))
                } else {
                    val newUsd = currentWallet.usdBalance + totalUsdValue
                    val newBtc = currentWallet.btcBalance - btcAmount
                    val tradeEntity = TradeEntity(
                        type = "SELL",
                        btcAmount = btcAmount,
                        usdPrice = currentPrice,
                        totalUsdValue = totalUsdValue
                    )
                    tradingDao.executeTrade(newUsd, newBtc, tradeEntity)
                    TradeResult.Success(
                        TradeOrder(
                            type = TradeType.SELL,
                            btcAmount = btcAmount,
                            usdPrice = currentPrice,
                            totalUsdValue = totalUsdValue
                        )
                    )
                }
            }
        }
    }

    override suspend fun resetAccount(): Unit = withContext(Dispatchers.IO) {
        tradingDao.resetAccount(10000.0)
    }
}