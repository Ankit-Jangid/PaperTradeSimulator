package com.example.papertradingsimulator.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.papertradingsimulator.R
import com.example.papertradingsimulator.data.local.entity.UserWalletEntity
import com.example.papertradingsimulator.domain.model.TradeType
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

@Composable
fun OrderPanel(
    orderType: TradeType,
    amountInput: String,
    isAmountInBtc: Boolean,
    currentPrice: BigDecimal,
    wallet: UserWalletEntity,
    isExecuting: Boolean,
    onOrderTypeChanged: (TradeType) -> Unit,
    onAmountInputChanged: (String) -> Unit,
    onToggleUnit: () -> Unit,
    onPercentageSelected: (Int) -> Unit,
    onExecuteOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBuy = orderType == TradeType.BUY
    val buyColor = Color(0xFF00C853)
    val sellColor = Color(0xFFFF3D00)

    val availableStr = if (isBuy) {
        "Available: $%,.2f USD".format(Locale.US, wallet.usdBalance.toDouble())
    } else {
        "Available: %.6f BTC".format(Locale.US, wallet.btcBalance.toDouble())
    }

    // Estimate calculation readout
    val inputBd = try { BigDecimal(amountInput) } catch (e: Exception) { null }
    val hasPrice = currentPrice.compareTo(BigDecimal.ZERO) > 0
    val equivalentStr = if (inputBd != null && inputBd.compareTo(BigDecimal.ZERO) > 0 && hasPrice) {
        if (isAmountInBtc) {
            "≈ $%,.2f USD".format(Locale.US, inputBd.multiply(currentPrice).toDouble())
        } else {
            "≈ %.6f BTC".format(Locale.US, inputBd.divide(currentPrice, 8, RoundingMode.HALF_UP).toDouble())
        }
    } else null

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Buy / Sell Toggle Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val buyBg by animateColorAsState(
                    targetValue = if (isBuy) buyColor else Color.Transparent,
                    label = "BuyBg"
                )
                val sellBg by animateColorAsState(
                    targetValue = if (!isBuy) sellColor else Color.Transparent,
                    label = "SellBg"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(buyBg)
                        .clickable { onOrderTypeChanged(TradeType.BUY) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.buy_btc),
                        fontWeight = FontWeight.Bold,
                        color = if (isBuy) Color.White else Color.Gray
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(sellBg)
                        .clickable { onOrderTypeChanged(TradeType.SELL) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.sell_btc),
                        fontWeight = FontWeight.Bold,
                        color = if (!isBuy) Color.White else Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Available Balance label & Unit Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = availableStr,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.clickable { onToggleUnit() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAmountInBtc) stringResource(R.string.unit_btc) else stringResource(R.string.unit_usd),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = stringResource(R.string.toggle_unit),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Amount Input Field
            OutlinedTextField(
                value = amountInput,
                onValueChange = onAmountInputChanged,
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(text = if (isAmountInBtc) stringResource(R.string.amount_in_btc) else stringResource(R.string.amount_in_usd))
                },
                placeholder = {
                    Text(text = if (isAmountInBtc) "0.000000" else "0.00")
                },
                trailingIcon = {
                    Text(
                        text = if (isAmountInBtc) "BTC" else "USD",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Equivalent calculation note
            equivalentStr?.let { eq ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = eq,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.End)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Percentage Quick Buttons (25%, 50%, 75%, 100%)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(25, 50, 75, 100).forEach { pct ->
                    OutlinedButton(
                        onClick = { onPercentageSelected(pct) },
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$pct%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Execute Button
            val activeColor = if (isBuy) buyColor else sellColor
            Button(
                onClick = onExecuteOrder,
                enabled = !isExecuting && hasPrice,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = activeColor,
                    contentColor = Color.White
                )
            ) {
                if (isExecuting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    val actionName = if (isBuy) stringResource(R.string.buy) else stringResource(R.string.sell)
                    Text(
                        text = "$actionName BTC @ $%,.2f".format(Locale.US, currentPrice.toDouble()),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}