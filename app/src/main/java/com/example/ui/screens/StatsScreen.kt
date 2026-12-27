package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionType
import com.example.ui.components.AmountText
import com.example.ui.components.BalanceLineChart
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.GlassCard
import com.example.ui.components.HealthScoreRing
import com.example.ui.components.MonthSelectorPill
import com.example.ui.components.SixMonthBarChart
import com.example.ui.theme.KauriThemeExtras
import com.example.viewmodel.KauriUiState
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    state: KauriUiState,
    contentBottomPadding: PaddingValues,
    onShiftMonth: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = KauriThemeExtras.colors
    var donutType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }

    val slices = if (donutType == TransactionType.EXPENSE) state.expenseSlices else state.incomeSlices
    val totalForDonut = if (donutType == TransactionType.EXPENSE) state.monthExpense else state.monthIncome
    val health = state.healthScore

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = contentBottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Statistiques",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                MonthSelectorPill(
                    yearMonth = state.selectedYearMonth,
                    onPrevious = { onShiftMonth(-1) },
                    onNext = { onShiftMonth(1) }
                )
            }
        }

        // Summary KPI Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    Text("Taux d'épargne", style = MaterialTheme.typography.labelMedium, color = extras.mutedText)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${(health.savingsRate * 100f).roundToInt()} %",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (health.savingsRate >= 0.1f) extras.income else extras.warning
                    )
                }
                GlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    Text("Projection dépenses", style = MaterialTheme.typography.labelMedium, color = extras.mutedText)
                    Spacer(Modifier.height(4.dp))
                    AmountText(
                        amount = health.projectedEndOfMonthExpense,
                        currency = state.currency,
                        discreet = state.prefs.discreetMode,
                        compact = true,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // Financial Health Detailed Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HealthScoreRing(score = health.score, size = 90.dp, strokeWidth = 9.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Score de santé : ${health.gradeLabel}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = health.advice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = extras.mutedText
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScoreMetricBar("Capacité d'épargne", health.savingsRateScore, 35, extras.income)
                    ScoreMetricBar("Maîtrise des budgets", health.budgetAdherenceScore, 25, MaterialTheme.colorScheme.primary)
                    ScoreMetricBar("Matelas de sécurité", health.emergencyScore, 25, extras.accent)
                    ScoreMetricBar("Progression objectifs", health.goalMomentumScore, 15, extras.transfer)
                }
            }
        }

        // Category Donut Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Répartition par catégorie",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = donutType == TransactionType.EXPENSE,
                        onClick = {
                            donutType = TransactionType.EXPENSE
                            selectedCategoryId = null
                        },
                        label = { Text("Dépenses") }
                    )
                    FilterChip(
                        selected = donutType == TransactionType.INCOME,
                        onClick = {
                            donutType = TransactionType.INCOME
                            selectedCategoryId = null
                        },
                        label = { Text("Revenus") }
                    )
                }
                Spacer(Modifier.height(14.dp))
                CategoryDonutChart(
                    slices = slices,
                    total = totalForDonut,
                    currency = state.currency,
                    discreet = state.prefs.discreetMode,
                    selectedCategoryId = selectedCategoryId,
                    onSelectCategory = { selectedCategoryId = it }
                )
            }
        }

        // 6-Month Bar Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Revenus vs Dépenses (6 mois)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                SixMonthBarChart(
                    points = state.sixMonthSeries,
                    currency = state.currency,
                    discreet = state.prefs.discreetMode
                )
            }
        }

        // Balance Evolution Line Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Évolution du solde",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                BalanceLineChart(
                    points = state.balanceEvolution,
                    currency = state.currency,
                    discreet = state.prefs.discreetMode
                )
            }
        }
    }
}

@Composable
private fun ScoreMetricBar(
    label: String,
    value: Int,
    max: Int,
    color: androidx.compose.ui.graphics.Color
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$value / $max", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = color)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (value.toFloat() / max.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            strokeCap = StrokeCap.Round
        )
    }
}
