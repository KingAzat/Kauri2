package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.service.BalanceTrendPoint
import com.example.service.CategorySlice
import com.example.service.CurrencyFormatter
import com.example.service.KauriCurrency
import com.example.service.MonthlyFlowPoint
import com.example.ui.theme.KauriThemeExtras
import kotlin.math.max

/**
 * Animated radial gauge for the 0–100 financial health score.
 */
@Composable
fun HealthScoreRing(
    score: Int,
    size: Dp = 84.dp,
    strokeWidth: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val extras = KauriThemeExtras.colors
    val ringColor = when {
        score >= 70 -> extras.income
        score >= 50 -> extras.warning
        else -> extras.danger
    }
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val sweep by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "health_sweep"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "/100",
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedText
            )
        }
    }
}

/**
 * Interactive Donut chart showing monthly category distribution.
 */
@Composable
fun CategoryDonutChart(
    slices: List<CategorySlice>,
    total: Double,
    currency: KauriCurrency,
    discreet: Boolean,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val selected = slices.firstOrNull { it.categoryId == selectedCategoryId }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(196.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 26.dp.toPx()
                val inset = stroke / 2f + 4.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)

                if (slices.isEmpty() || total <= 0.0) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke)
                    )
                } else {
                    var startAngle = -90f
                    slices.forEach { slice ->
                        val rawSweep = (slice.amount / total * 360.0).toFloat()
                        val gap = if (slices.size > 1) 2.5f else 0f
                        val isHighlighted = selectedCategoryId == null || selectedCategoryId == slice.categoryId
                        val actualStroke = if (selectedCategoryId == slice.categoryId) stroke + 6.dp.toPx() else stroke
                        drawArc(
                            color = Color(slice.colorHex).copy(alpha = if (isHighlighted) 1f else 0.30f),
                            startAngle = startAngle + gap / 2f,
                            sweepAngle = max(1f, rawSweep - gap),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = actualStroke, cap = StrokeCap.Butt)
                        )
                        startAngle += rawSweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 28.dp)) {
                Text(
                    text = selected?.name ?: "Total",
                    style = MaterialTheme.typography.labelMedium,
                    color = KauriThemeExtras.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                AmountText(
                    amount = selected?.amount ?: total,
                    currency = currency,
                    discreet = discreet,
                    compact = true,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                if (selected != null) {
                    Text(
                        text = "${selected.percentage.toInt()} %",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(selected.colorHex)
                    )
                }
            }
        }

        if (slices.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                slices.forEach { slice ->
                    val isSelected = selectedCategoryId == slice.categoryId
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) Color(slice.colorHex).copy(alpha = 0.14f) else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .clickable {
                                onSelectCategory(if (isSelected) null else slice.categoryId)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconBadge(iconKey = slice.iconKey, colorHex = slice.colorHex, size = 32.dp, iconSize = 16.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = slice.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${slice.percentage.toInt()} %",
                                style = MaterialTheme.typography.labelMedium,
                                color = KauriThemeExtras.colors.mutedText,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            AmountText(
                                amount = slice.amount,
                                currency = currency,
                                discreet = discreet,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 6-month Income vs Expense grouped bar chart.
 */
@Composable
fun SixMonthBarChart(
    points: List<MonthlyFlowPoint>,
    currency: KauriCurrency,
    discreet: Boolean,
    modifier: Modifier = Modifier
) {
    val extras = KauriThemeExtras.colors
    val incomeColor = extras.income
    val expenseColor = extras.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val maxVal = max(
        1.0,
        points.maxOfOrNull { max(it.income, it.expense) } ?: 1.0
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(color = incomeColor, label = "Revenus")
            LegendDot(color = expenseColor, label = "Dépenses")
            Spacer(Modifier.weight(1f))
            Text(
                text = "Max: ${CurrencyFormatter.format(maxVal, currency, discreet = discreet, compact = true)}",
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedText
            )
        }
        Spacer(Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
        ) {
            val h = size.height
            val w = size.width
            // Horizontal reference lines
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = h * (1f - frac)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            if (points.isEmpty()) return@Canvas
            val groupW = w / points.size
            val barW = (groupW * 0.28f).coerceAtMost(18.dp.toPx())
            val gap = 4.dp.toPx()

            points.forEachIndexed { idx, pt ->
                val cx = groupW * idx + groupW / 2f
                val incH = ((pt.income / maxVal) * (h - 6.dp.toPx())).toFloat().coerceAtLeast(if (pt.income > 0) 4f else 0f)
                val expH = ((pt.expense / maxVal) * (h - 6.dp.toPx())).toFloat().coerceAtLeast(if (pt.expense > 0) 4f else 0f)

                drawRoundRect(
                    color = incomeColor,
                    topLeft = Offset(cx - barW - gap / 2f, h - incH),
                    size = Size(barW, incH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = expenseColor,
                    topLeft = Offset(cx + gap / 2f, h - expH),
                    size = Size(barW, expH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Text(
                    text = pt.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.mutedText,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

/**
 * Smooth balance evolution line chart with gradient area fill.
 */
@Composable
fun BalanceLineChart(
    points: List<BalanceTrendPoint>,
    currency: KauriCurrency,
    discreet: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val extras = KauriThemeExtras.colors

    if (points.size < 2) {
        Text(
            text = "Ajoutez davantage d'opérations pour afficher l'évolution du solde.",
            style = MaterialTheme.typography.bodyMedium,
            color = extras.mutedText,
            modifier = modifier
        )
        return
    }

    val minVal = points.minOf { it.balance }
    val maxVal = points.maxOf { it.balance }
    val range = (maxVal - minVal).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "Min: ${CurrencyFormatter.format(minVal, currency, discreet = discreet, compact = true)}",
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedText
            )
            Text(
                text = "Max: ${CurrencyFormatter.format(maxVal, currency, discreet = discreet, compact = true)}",
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedText
            )
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
        ) {
            val h = size.height - 12.dp.toPx()
            val w = size.width
            val stepX = w / (points.size - 1).coerceAtLeast(1)

            drawLine(gridColor, Offset(0f, h), Offset(w, h), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 1.dp.toPx())

            val coords = points.mapIndexed { i, pt ->
                val yNorm = ((pt.balance - minVal) / range).toFloat()
                Offset(i * stepX, h - yNorm * (h - 14.dp.toPx()) + 6.dp.toPx())
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, h)
                lineTo(coords.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.28f), Color.Transparent),
                    startY = 0f,
                    endY = h
                )
            )
            drawPath(
                path = linePath,
                color = primaryColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            coords.forEach { pt ->
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
                drawCircle(color = primaryColor, radius = 3.5.dp.toPx(), center = pt)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.mutedText,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(modifier = Modifier.size(10.dp), shape = CircleShape, color = color) {}
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
