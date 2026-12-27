package com.example.service

import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

data class AccountBalance(
    val account: AccountEntity,
    val balance: Double
)

data class BudgetProgress(
    val budget: BudgetEntity,
    val category: CategoryEntity?,
    val spent: Double,
    val ratio: Float
)

data class CategorySlice(
    val categoryId: Long,
    val name: String,
    val colorHex: Long,
    val iconKey: String,
    val amount: Double,
    val percentage: Float
)

data class MonthlyFlowPoint(
    val yearMonth: String,
    val shortLabel: String,
    val income: Double,
    val expense: Double,
    val net: Double
)

data class BalanceTrendPoint(
    val label: String,
    val balance: Double
)

data class HealthScoreBreakdown(
    val score: Int, // 0..100
    val gradeLabel: String,
    val savingsRate: Float,
    val budgetAdherenceScore: Int,
    val savingsRateScore: Int,
    val emergencyScore: Int,
    val goalMomentumScore: Int,
    val projectedEndOfMonthExpense: Double,
    val projectedEndOfMonthNet: Double,
    val advice: String
)

object FinancialHealthService {
    fun yearMonthOf(epochMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun formatYearMonthLabel(yearMonth: String): String {
        return try {
            val sdfIn = SimpleDateFormat("yyyy-MM", Locale.US)
            val sdfOut = SimpleDateFormat("MMMM yyyy", Locale.FRANCE)
            val date = sdfIn.parse(yearMonth) ?: return yearMonth
            sdfOut.format(date).replaceFirstChar { it.titlecase(Locale.FRANCE) }
        } catch (_: Exception) {
            yearMonth
        }
    }

    fun computeAccountBalances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): List<AccountBalance> {
        val deltas = mutableMapOf<Long, Double>()
        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> deltas[tx.accountId] = (deltas[tx.accountId] ?: 0.0) + tx.amount
                TransactionType.EXPENSE -> deltas[tx.accountId] = (deltas[tx.accountId] ?: 0.0) - tx.amount
                TransactionType.TRANSFER -> {
                    deltas[tx.accountId] = (deltas[tx.accountId] ?: 0.0) - tx.amount
                    tx.toAccountId?.let { dest ->
                        deltas[dest] = (deltas[dest] ?: 0.0) + tx.amount
                    }
                }
            }
        }
        return accounts.map { acc ->
            AccountBalance(account = acc, balance = acc.initialBalance + (deltas[acc.id] ?: 0.0))
        }
    }

    fun computeBudgetProgress(
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        yearMonth: String
    ): List<BudgetProgress> {
        val catMap = categories.associateBy { it.id }
        val spentByCat = transactions
            .filter { it.type == TransactionType.EXPENSE && yearMonthOf(it.dateEpochMs) == yearMonth }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        return budgets
            .filter { it.yearMonth == yearMonth }
            .map { budget ->
                val spent = spentByCat[budget.categoryId] ?: 0.0
                val ratio = if (budget.limitAmount > 0.0) (spent / budget.limitAmount).toFloat() else 0f
                BudgetProgress(
                    budget = budget,
                    category = catMap[budget.categoryId],
                    spent = spent,
                    ratio = ratio
                )
            }
            .sortedByDescending { it.ratio }
    }

    fun computeCategorySlices(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        yearMonth: String,
        type: String = TransactionType.EXPENSE
    ): List<CategorySlice> {
        val catMap = categories.associateBy { it.id }
        val monthTxs = transactions.filter { it.type == type && yearMonthOf(it.dateEpochMs) == yearMonth }
        val total = monthTxs.sumOf { it.amount }
        if (total <= 0.0) return emptyList()

        return monthTxs
            .groupBy { it.categoryId ?: -1L }
            .map { (catId, list) ->
                val cat = catMap[catId]
                val sum = list.sumOf { it.amount }
                CategorySlice(
                    categoryId = catId,
                    name = cat?.name ?: "Autre",
                    colorHex = cat?.colorHex ?: 0xFF5B7596,
                    iconKey = cat?.iconKey ?: "category",
                    amount = sum,
                    percentage = ((sum / total) * 100.0).toFloat()
                )
            }
            .sortedByDescending { it.amount }
    }

    fun computeSixMonthSeries(
        transactions: List<TransactionEntity>,
        endYearMonth: String
    ): List<MonthlyFlowPoint> {
        val shortMonthFmt = SimpleDateFormat("MMM", Locale.FRANCE)
        val inFmt = SimpleDateFormat("yyyy-MM", Locale.US)

        return (5 downTo 0).map { back ->
            val ym = shiftYearMonth(endYearMonth, -back)
            val monthTxs = transactions.filter { yearMonthOf(it.dateEpochMs) == ym }
            val inc = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            val exp = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            val label = try {
                shortMonthFmt.format(inFmt.parse(ym)!!).replace(".", "").take(3)
                    .replaceFirstChar { it.titlecase(Locale.FRANCE) }
            } catch (_: Exception) {
                ym.takeLast(2)
            }
            MonthlyFlowPoint(ym, label, inc, exp, inc - exp)
        }
    }

    fun computeBalanceEvolution(
        accountBalances: List<AccountBalance>,
        monthlySeries: List<MonthlyFlowPoint>
    ): List<BalanceTrendPoint> {
        val currentTotal = accountBalances.filter { !it.account.isArchived }.sumOf { it.balance }
        val points = mutableListOf<BalanceTrendPoint>()
        var running = currentTotal
        for (i in monthlySeries.indices.reversed()) {
            points.add(0, BalanceTrendPoint(monthlySeries[i].shortLabel, running))
            running -= monthlySeries[i].net
        }
        return points
    }

    fun recommendedMonthlySaving(goal: SavingsGoalEntity): Double? {
        val remaining = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0.0)
        if (remaining <= 0.0) return 0.0
        val targetMs = goal.targetDateEpochMs ?: return null
        val diffDays = ((targetMs - System.currentTimeMillis()) / (1000L * 60 * 60 * 24)).coerceAtLeast(1L)
        val months = ceil(diffDays / 30.0).coerceAtLeast(1.0)
        return remaining / months
    }

    fun computeHealthScore(
        monthIncome: Double,
        monthExpense: Double,
        totalLiquidBalance: Double,
        budgetProgress: List<BudgetProgress>,
        goals: List<SavingsGoalEntity>,
        yearMonth: String
    ): HealthScoreBreakdown {
        if (monthIncome == 0.0 && monthExpense == 0.0 && totalLiquidBalance == 0.0 && budgetProgress.isEmpty() && goals.isEmpty()) {
            return HealthScoreBreakdown(
                score = 0,
                gradeLabel = "En attente",
                savingsRate = 0f,
                budgetAdherenceScore = 0,
                savingsRateScore = 0,
                emergencyScore = 0,
                goalMomentumScore = 0,
                projectedEndOfMonthExpense = 0.0,
                projectedEndOfMonthNet = 0.0,
                advice = "Ajoutez vos premiers revenus et dépenses pour calculer votre score."
            )
        }
        // 1. Savings Rate (0..35)
        val savingsRate = if (monthIncome > 0.0) {
            ((monthIncome - monthExpense) / monthIncome).toFloat().coerceIn(-0.5f, 1f)
        } else if (monthExpense > 0.0) -0.25f else 0f

        val savingsScore = when {
            savingsRate >= 0.25f -> 35
            savingsRate >= 0.15f -> 28
            savingsRate >= 0.08f -> 21
            savingsRate >= 0.0f -> 14
            else -> 5
        }

        // 2. Budget Adherence (0..25)
        val budgetScore = if (budgetProgress.isEmpty()) 15 else {
            val ratios = budgetProgress.map { it.ratio }
            val overCount = ratios.count { it > 1.0f }
            val warnCount = ratios.count { it in 0.8f..1.0f }
            (25 - overCount * 7 - warnCount * 3).coerceIn(4, 25)
        }

        // 3. Emergency Cushion vs monthly expenses (0..25)
        val baselineExp = monthExpense.coerceAtLeast(50_000.0)
        val monthsCovered = (totalLiquidBalance / baselineExp).coerceAtLeast(0.0)
        val emergencyScore = when {
            monthsCovered >= 6.0 -> 25
            monthsCovered >= 3.0 -> 20
            monthsCovered >= 1.5 -> 14
            monthsCovered >= 0.5 -> 9
            else -> 4
        }

        // 4. Goals Momentum (0..15)
        val goalScore = if (goals.isEmpty()) 7 else {
            val avgProgress = goals.map {
                if (it.targetAmount > 0.0) (it.currentAmount / it.targetAmount).coerceIn(0.0, 1.0) else 0.0
            }.average()
            (5 + avgProgress * 10).roundToInt().coerceIn(5, 15)
        }

        val totalScore = (savingsScore + budgetScore + emergencyScore + goalScore).coerceIn(0, 100)
        val grade = when {
            totalScore >= 85 -> "Excellente"
            totalScore >= 70 -> "Solide"
            totalScore >= 52 -> "Équilibrée"
            totalScore >= 35 -> "À surveiller"
            else -> "Fragile"
        }

        // End-of-month projection
        val nowCal = Calendar.getInstance()
        val currentYm = yearMonthOf(nowCal.timeInMillis)
        val projectedExp = if (yearMonth == currentYm) {
            val dayOfMonth = nowCal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            val totalDays = nowCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            (monthExpense / dayOfMonth) * totalDays
        } else {
            monthExpense
        }
        val projectedNet = monthIncome - projectedExp

        val advice = when {
            budgetProgress.any { it.ratio >= 1f } -> {
                val top = budgetProgress.first { it.ratio >= 1f }
                "Budget « ${top.category?.name ?: "catégorie"} » dépassé. Ralentissez ce poste d'ici la fin du mois."
            }
            savingsRate < 0.1f -> "Votre taux d'épargne est bas ce mois-ci. Essayez de mettre de côté 10 % dès la réception de vos revenus."
            budgetProgress.any { it.ratio >= 0.8f } -> {
                val top = budgetProgress.first { it.ratio >= 0.8f }
                "Attention : « ${top.category?.name ?: "catégorie"} » approche de son plafond (${(top.ratio * 100).roundToInt()} %)."
            }
            monthsCovered < 3.0 -> "Continuez d'alimenter votre fonds d'urgence pour atteindre 3 mois de dépenses."
            else -> "Très bonne maîtrise financière ce mois-ci ! Maintenez ce rythme d'épargne."
        }

        return HealthScoreBreakdown(
            score = totalScore,
            gradeLabel = grade,
            savingsRate = savingsRate,
            budgetAdherenceScore = budgetScore,
            savingsRateScore = savingsScore,
            emergencyScore = emergencyScore,
            goalMomentumScore = goalScore,
            projectedEndOfMonthExpense = projectedExp,
            projectedEndOfMonthNet = projectedNet,
            advice = advice
        )
    }
}
