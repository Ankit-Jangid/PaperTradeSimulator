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
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

class TradingRepositoryImpl @Inject constructor(
    private val tradingDao: TradingDao
) : TradingRepository {

    override fun getWalletFlow(): Flow<UserWalletEntity> {
        return tradingDao.getWalletFlow().map { wallet ->
            wallet ?: UserWalletEntity(
                id = 1,
                usdBalance = BigDecimal("10000.00"),
                btcBalance = BigDecimal("0.00000000")
            )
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
        btcAmount: BigDecimal,
        currentPrice: BigDecimal
    ): TradeResult = withContext(Dispatchers.IO) {
        if (btcAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return@withContext TradeResult.Error("Order amount must be greater than zero")
        }
        if (currentPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return@withContext TradeResult.Error("Live price is not available")
        }

        val currentWallet = tradingDao.getWalletDirect()
            ?: UserWalletEntity(
                id = 1,
                usdBalance = BigDecimal("10000.00"),
                btcBalance = BigDecimal("0.00000000")
            )

        val totalUsdValue = btcAmount.multiply(currentPrice).setScale(2, RoundingMode.HALF_UP)

        return@withContext when (type) {
            TradeType.BUY -> {
                if (currentWallet.usdBalance.compareTo(totalUsdValue) < 0) {
                    TradeResult.Error("Insufficient USD balance (Need $%.2f, Have $%.2f)".format(totalUsdValue.toDouble(), currentWallet.usdBalance.toDouble()))
                } else {
                    val rawUsd = currentWallet.usdBalance.subtract(totalUsdValue).setScale(2, RoundingMode.HALF_UP)
                    val rawBtc = currentWallet.btcBalance.add(btcAmount).setScale(8, RoundingMode.HALF_UP)
                    val newUsd = if (rawUsd.compareTo(BigDecimal.ZERO) < 0) BigDecimal.ZERO else rawUsd
                    val newBtc = if (rawBtc.compareTo(BigDecimal.ZERO) < 0) BigDecimal.ZERO else rawBtc
                    val tradeEntity = TradeEntity(
                        type = "BUY",
                        btcAmount = btcAmount.setScale(8, RoundingMode.HALF_UP),
                        usdPrice = currentPrice.setScale(2, RoundingMode.HALF_UP),
                        totalUsdValue = totalUsdValue
                    )
                    tradingDao.executeTrade(newUsd, newBtc, tradeEntity)
                    TradeResult.Success(
                        TradeOrder(
                            type = TradeType.BUY,
                            btcAmount = btcAmount.setScale(8, RoundingMode.HALF_UP),
                            usdPrice = currentPrice.setScale(2, RoundingMode.HALF_UP),
                            totalUsdValue = totalUsdValue
                        )
                    )
                }
            }
            TradeType.SELL -> {
                if (currentWallet.btcBalance.compareTo(btcAmount) < 0) {
                    TradeResult.Error("Insufficient BTC balance (Need %.6f BTC, Have %.6f BTC)".format(btcAmount.toDouble(), currentWallet.btcBalance.toDouble()))
                } else {
                    val rawUsd = currentWallet.usdBalance.add(totalUsdValue).setScale(2, RoundingMode.HALF_UP)
                    val rawBtc = currentWallet.btcBalance.subtract(btcAmount).setScale(8, RoundingMode.HALF_UP)
                    val newUsd = if (rawUsd.compareTo(BigDecimal.ZERO) < 0) BigDecimal.ZERO else rawUsd
                    val newBtc = if (rawBtc.compareTo(BigDecimal.ZERO) < 0) BigDecimal.ZERO else rawBtc
                    val tradeEntity = TradeEntity(
                        type = "SELL",
                        btcAmount = btcAmount.setScale(8, RoundingMode.HALF_UP),
                        usdPrice = currentPrice.setScale(2, RoundingMode.HALF_UP),
                        totalUsdValue = totalUsdValue
                    )
                    tradingDao.executeTrade(newUsd, newBtc, tradeEntity)
                    TradeResult.Success(
                        TradeOrder(
                            type = TradeType.SELL,
                            btcAmount = btcAmount.setScale(8, RoundingMode.HALF_UP),
                            usdPrice = currentPrice.setScale(2, RoundingMode.HALF_UP),
                            totalUsdValue = totalUsdValue
                        )
                    )
                }
            }
        }
    }

    override suspend fun resetAccount(): Unit = withContext(Dispatchers.IO) {
        tradingDao.resetAccount(BigDecimal("10000.00"))
    }
}