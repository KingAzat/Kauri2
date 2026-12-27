package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object TransactionType {
    const val EXPENSE = "EXPENSE"
    const val INCOME = "INCOME"
    const val TRANSFER = "TRANSFER"
}

object AccountKind {
    const val CASH = "CASH"
    const val WAVE = "WAVE"
    const val ORANGE_MONEY = "ORANGE_MONEY"
    const val MTN_MOMO = "MTN_MOMO"
    const val BANK = "BANK"
    const val CARD = "CARD"
    const val SAVINGS = "SAVINGS"
}

object RecurrenceFrequency {
    const val DAILY = "DAILY"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String,
    val iconKey: String,
    val colorHex: Long,
    val initialBalance: Double = 0.0,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // EXPENSE or INCOME
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean = false
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String, // EXPENSE, INCOME, TRANSFER
    val amount: Double,
    val categoryId: Long? = null,
    val accountId: Long,
    val toAccountId: Long? = null,
    val dateEpochMs: Long = System.currentTimeMillis(),
    val note: String = "",
    val receiptUri: String? = null,
    val recurringId: Long? = null,
    val source: String = "MANUAL", // MANUAL, VOICE_AI, VOICE_LOCAL, RECURRING
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val yearMonth: String, // YYYY-MM
    val limitAmount: Double,
    val alerted80: Boolean = false,
    val alerted100: Boolean = false
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val targetDateEpochMs: Long? = null,
    val iconKey: String = "savings",
    val colorHex: Long = 0xFF0E5A47,
    val linkedAccountId: Long? = null
)

@Entity(tableName = "recurring_transactions")
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String,
    val amount: Double,
    val categoryId: Long? = null,
    val accountId: Long,
    val toAccountId: Long? = null,
    val frequency: String = RecurrenceFrequency.MONTHLY,
    val nextDueEpochMs: Long,
    val lastGeneratedEpochMs: Long? = null,
    val note: String = "",
    val active: Boolean = true
)
