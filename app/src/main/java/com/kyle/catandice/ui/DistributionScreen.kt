package com.kyle.catandice.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyle.catandice.GameState
import com.kyle.catandice.TotalStat
import com.kyle.catandice.formatDuration
import com.kyle.catandice.nameFor
import com.kyle.catandice.recordedDuration
import java.util.Locale
import kotlin.math.max

@Composable
fun DistributionScreen(
    state: GameState,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.count == 0) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "No rolls yet",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Roll to start this game. Each total from 2 to 12 will sit next to the count fair dice would produce.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
        return
    }

    val stats = state.distribution
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = state.count.toString(),
                style = TextStyle(
                    fontFamily = FrauncesFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 64.sp,
                    lineHeight = 64.sp,
                    fontFeatureSettings = "lnum, tnum",
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (state.count == 1) "roll" else "rolls",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        Text(
            "Dice time ${formatDuration(recordedDuration(state.rolls))} · first roll to last roll",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Filled bars are this game. Pale bars are fair dice: rolls × that total’s share of 36.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Legend()
        Spacer(Modifier.height(18.dp))
        DistributionChart(stats)
        Spacer(Modifier.height(28.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Recent",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onUndo) {
                Text("Undo")
            }
        }
        val recent = state.rolls.takeLast(12).asReversed()
        recent.forEachIndexed { index, roll ->
            HistoryRow(roll.first, roll.second, roll.total, state.nameFor(roll.playerId))
            if (index < recent.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                )
            }
        }
    }
}

@Composable
private fun Legend() {
    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
        LegendSwatch(MaterialTheme.colorScheme.primary, "This game")
        LegendSwatch(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), "Fair dice")
    }
}

@Composable
private fun LegendSwatch(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 18.dp, height = 10.dp)
                .background(color, RoundedCornerShape(50)),
        )
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun DistributionChart(stats: List<TotalStat>) {
    val maxValue = stats.maxOf { max(it.count.toDouble(), it.expected) }.coerceAtLeast(1.0)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        stats.forEach { stat ->
            DistributionRow(stat, maxValue)
        }
    }
}

@Composable
private fun DistributionRow(stat: TotalStat, maxValue: Double) {
    val scheme = MaterialTheme.colorScheme
    val robber = stat.total == 7
    val labelColor = if (robber) scheme.tertiary else scheme.onSurfaceVariant
    val countColor = if (robber) scheme.tertiary else scheme.onSurface
    val barColor = if (robber) scheme.tertiary else scheme.primary
    val fair = String.format(Locale.US, "%.1f", stat.expected)
    val counted = if (stat.count == 1) "1 roll" else "${stat.count} rolls"
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (robber) {
                    Modifier
                        .background(scheme.tertiary.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                } else {
                    Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                },
            )
            .semantics {
                contentDescription = "Total ${stat.total}: $counted, fair $fair"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stat.total.toString(),
            modifier = Modifier.width(26.dp),
            color = labelColor,
            fontWeight = if (robber) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 14.sp,
            fontFamily = JakartaFamily,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.width(8.dp))
        Canvas(
            Modifier
                .weight(1f)
                .height(16.dp),
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            fun widthFor(value: Double): Float =
                (value / maxValue * size.width).toFloat().coerceIn(0f, size.width)

            drawRoundRect(
                color = scheme.onSurface.copy(alpha = 0.06f),
                size = Size(size.width, size.height),
                cornerRadius = radius,
            )
            val ghost = widthFor(stat.expected)
            if (ghost > 0f) {
                drawRoundRect(
                    color = scheme.primary.copy(alpha = 0.22f),
                    size = Size(ghost, size.height),
                    cornerRadius = radius,
                )
            }
            val actual = widthFor(stat.count.toDouble()).let { width ->
                if (stat.count > 0) max(width, size.height) else 0f
            }.coerceAtMost(size.width)
            if (actual > 0f) {
                drawRoundRect(
                    color = barColor,
                    size = Size(actual, size.height),
                    cornerRadius = radius,
                )
            }
            if (stat.expected > 0.0) {
                val tick = 2.dp.toPx()
                val x = (ghost - tick / 2f).coerceIn(0f, size.width - tick)
                drawRoundRect(
                    color = scheme.onSurface.copy(alpha = 0.55f),
                    topLeft = Offset(x, 0f),
                    size = Size(tick, size.height),
                    cornerRadius = CornerRadius(tick / 2f, tick / 2f),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = stat.count.toString(),
            modifier = Modifier.width(36.dp),
            color = countColor,
            style = TextStyle(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                fontFamily = JakartaFamily,
                fontFeatureSettings = "tnum",
            ),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun HistoryRow(first: Int, second: Int, total: Int, player: String?) {
    val robber = total == 7
    Row(
        Modifier
            .fillMaxWidth()
            .height(46.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (player != null) {
            Text(
                player,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.widthIn(max = 120.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            "$first  +  $second",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.weight(1f))
        if (robber) {
            Text(
                "Robber",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        Text(
            text = total.toString(),
            fontFamily = FrauncesFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            color = if (robber) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
