package com.example.papertradingsimulator.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.papertradingsimulator.R
import com.example.papertradingsimulator.domain.model.ConnectionStatus
import com.example.papertradingsimulator.domain.model.LiveTicker
import java.math.BigDecimal
import java.util.Locale

@Composable
fun MarketHeader(
    ticker: LiveTicker,
    connectionStatus: ConnectionStatus,
    modifier: Modifier = Modifier
) {
    val isPositive = ticker.priceChange.compareTo(BigDecimal.ZERO) >= 0
    val changeColor = if (isPositive) Color(0xFF00C853) else Color(0xFFFF3D00)

    val liveStatus = stringResource(R.string.status_live)
    val connectingStatus = stringResource(R.string.status_connecting)
    val reconnectingStatus = stringResource(R.string.status_reconnecting)
    val offlineStatus = stringResource(R.string.status_offline)

    val (badgeBg, badgeText, dotColor) = when (connectionStatus) {
        ConnectionStatus.CONNECTED -> Triple(Color(0xFF1E382B), liveStatus, Color(0xFF00E676))
        ConnectionStatus.CONNECTING -> Triple(Color(0xFF382F1E), connectingStatus, Color(0xFFFFC107))
        ConnectionStatus.RECONNECTING -> Triple(Color(0xFF382F1E), reconnectingStatus, Color(0xFFFFC107))
        ConnectionStatus.OFFLINE -> Triple(Color(0xFF381E1E), offlineStatus, Color(0xFFFF5252))
    }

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
            // Top Row: Symbol & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.btc_usd_pair),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.spot_market),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Connection Status Badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = dotColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Middle Row: Price & 24h Change
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                val animatedPriceColor by animateColorAsState(
                    targetValue = if (isPositive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface,
                    label = "PriceColor"
                )

                val hasPrice = ticker.lastPrice.compareTo(BigDecimal.ZERO) > 0
                Text(
                    text = if (hasPrice) "$%,.2f".format(Locale.US, ticker.lastPrice.toDouble()) else "$ --.--",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = animatedPriceColor
                )

                if (hasPrice) {
                    val sign = if (isPositive) "+" else ""
                    val changeStr = "%s$%,.2f (%s%.2f%%)".format(
                        Locale.US,
                        sign,
                        ticker.priceChange.toDouble(),
                        sign,
                        ticker.priceChangePercent.toDouble()
                    )
                    Text(
                        text = changeStr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = changeColor,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom Row: 24h High / Low / Vol
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val hasHigh = ticker.highPrice.compareTo(BigDecimal.ZERO) > 0
                val hasLow = ticker.lowPrice.compareTo(BigDecimal.ZERO) > 0
                val hasVol = ticker.volume.compareTo(BigDecimal.ZERO) > 0

                MetricColumn(
                    label = stringResource(R.string.high_24h),
                    value = if (hasHigh) "$%,.2f".format(Locale.US, ticker.highPrice.toDouble()) else "--"
                )
                MetricColumn(
                    label = stringResource(R.string.low_24h),
                    value = if (hasLow) "$%,.2f".format(Locale.US, ticker.lowPrice.toDouble()) else "--"
                )
                MetricColumn(
                    label = stringResource(R.string.volume_24h),
                    value = if (hasVol) "%,.2f BTC".format(Locale.US, ticker.volume.toDouble()) else "--"
                )
            }
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp
        )
    }
}