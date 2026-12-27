package com.example.data.local

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class KauriRepository(private val db: KauriDatabase) {
    val accounts: Flow<List<AccountEntity>> = db.accountDao().observeAll()
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val transactions: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val budgets: Flow<List<BudgetEntity>> = db.budgetDao().observeAll()
    val savingsGoals: Flow<List<SavingsGoalEntity>> = db.savingsGoalDao().observeAll()
    val recurringItems: Flow<List<RecurringTransactionEntity>> = db.recurringDao().observeAll()

    suspend fun ensureSeeded() {
        DefaultSeedData.seedIfEmpty(db)
    }

    suspend fun resetToEmptyDefaults() {
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.budgetDao().deleteAll()
            db.savingsGoalDao().deleteAll()
            db.recurringDao().deleteAll()
            db.accountDao().deleteAll()
            db.categoryDao().deleteAll()
            DefaultSeedData.seedDefaultAccountsAndCategories(db)
        }
    }

    suspend fun clearAllData() {
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.budgetDao().deleteAll()
            db.savingsGoalDao().deleteAll()
            db.recurringDao().deleteAll()
            db.accountDao().deleteAll()
            db.categoryDao().deleteAll()
        }
    }

    // Accounts
    suspend fun saveAccount(account: AccountEntity): Long {
        return if (account.id == 0L) db.accountDao().insert(account)
        else {
            db.accountDao().update(account)
            account.id
        }
    }

    suspend fun deleteAccount(account: AccountEntity) = db.accountDao().delete(account)

    // Categories
    suspend fun saveCategory(category: CategoryEntity): Long {
        return if (category.id == 0L) db.categoryDao().insert(category)
        else {
            db.categoryDao().update(category)
            category.id
        }
    }

    suspend fun deleteCategory(category: CategoryEntity) = db.categoryDao().delete(category)

    // Transactions
    suspend fun saveTransaction(tx: TransactionEntity): Long {
        return if (tx.id == 0L) db.transactionDao().insert(tx)
        else {
            db.transactionDao().update(tx)
            tx.id
        }
    }

    suspend fun saveTransactions(list: List<TransactionEntity>) {
        db.transactionDao().insertAll(list)
    }

    suspend fun duplicateTransaction(tx: TransactionEntity): Long {
        val copy = tx.copy(
            id = 0L,
            dateEpochMs = System.currentTimeMillis(),
            createdAtMs = System.currentTimeMillis(),
            recurringId = null
        )
        return db.transactionDao().insert(copy)
    }

    suspend fun deleteTransaction(id: Long) = db.transactionDao().deleteById(id)

    // Budgets
    suspend fun saveBudget(budget: BudgetEntity): Long {
        val existing = db.budgetDao().getByMonth(budget.yearMonth)
            .firstOrNull { it.categoryId == budget.categoryId && it.id != budget.id }
        if (existing != null) {
            val updated = existing.copy(
                limitAmount = budget.limitAmount,
                alerted80 = false,
                alerted100 = false
            )
            db.budgetDao().update(updated)
            return updated.id
        }
        return if (budget.id == 0L) db.budgetDao().insert(budget)
        else {
            db.budgetDao().update(budget)
            budget.id
        }
    }

    suspend fun updateBudgetAlertFlags(budget: BudgetEntity) = db.budgetDao().update(budget)

    suspend fun deleteBudget(budget: BudgetEntity) = db.budgetDao().delete(budget)

    suspend fun carryOverBudgets(fromYearMonth: String, toYearMonth: String): Int {
        val prevBudgets = db.budgetDao().getByMonth(fromYearMonth)
        val currentBudgets = db.budgetDao().getByMonth(toYearMonth)
        val existingCats = currentBudgets.map { it.categoryId }.toSet()
        var added = 0
        prevBudgets.forEach { prev ->
            if (prev.categoryId !in existingCats) {
                db.budgetDao().insert(
                    BudgetEntity(
                        categoryId = prev.categoryId,
                        yearMonth = toYearMonth,
                        limitAmount = prev.limitAmount
                    )
                )
                added++
            }
        }
        return added
    }

    // Savings Goals
    suspend fun saveGoal(goal: SavingsGoalEntity): Long {
        return if (goal.id == 0L) db.savingsGoalDao().insert(goal)
        else {
            db.savingsGoalDao().update(goal)
            goal.id
        }
    }

    suspend fun adjustGoalAmount(goal: SavingsGoalEntity, delta: Double) {
        val next = (goal.currentAmount + delta).coerceAtLeast(0.0)
        db.savingsGoalDao().update(goal.copy(currentAmount = next))
    }

    suspend fun deleteGoal(goal: SavingsGoalEntity) = db.savingsGoalDao().delete(goal)

    // Recurring
    suspend fun saveRecurring(item: RecurringTransactionEntity): Long {
        return if (item.id == 0L) db.recurringDao().insert(item)
        else {
            db.recurringDao().update(item)
            item.id
        }
    }

    suspend fun deleteRecurring(item: RecurringTransactionEntity) = db.recurringDao().delete(item)

    suspend fun executeRecurringNow(item: RecurringTransactionEntity) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.transactionDao().insert(
                TransactionEntity(
                    title = item.title,
                    type = item.type,
                    amount = item.amount,
                    categoryId = item.categoryId,
                    accountId = item.accountId,
                    toAccountId = item.toAccountId,
                    dateEpochMs = now,
                    note = item.note.ifBlank { "Opération récurrente" },
                    recurringId = item.id,
                    source = "RECURRING"
                )
            )
            db.recurringDao().update(
                item.copy(
                    lastGeneratedEpochMs = now,
                    nextDueEpochMs = advanceDueDate(item.nextDueEpochMs, item.frequency)
                )
            )
        }
    }

    /**
     * Idempotent catch-up engine: generates all due recurring transactions up to [nowMs]
     * without duplicating already-generated occurrences.
     */
    suspend fun catchUpRecurringTransactions(nowMs: Long = System.currentTimeMillis()): Int {
        var generated = 0
        val all = db.recurringDao().getAll().filter { it.active }
        for (rule in all) {
            var due = rule.nextDueEpochMs
            var lastGen = rule.lastGeneratedEpochMs
            var safety = 0
            while (due <= nowMs && safety < 24) {
                safety++
                val exists = db.transactionDao().countForRecurringDue(rule.id, due) > 0
                if (!exists) {
                    db.transactionDao().insert(
                        TransactionEntity(
                            title = rule.title,
                            type = rule.type,
                            amount = rule.amount,
                            categoryId = rule.categoryId,
                            accountId = rule.accountId,
                            toAccountId = rule.toAccountId,
                            dateEpochMs = due,
                            note = rule.note.ifBlank { "Échéance automatique" },
                            recurringId = rule.id,
                            source = "RECURRING"
                        )
                    )
                    generated++
                }
                lastGen = due
                due = advanceDueDate(due, rule.frequency)
            }
            if (due != rule.nextDueEpochMs || lastGen != rule.lastGeneratedEpochMs) {
                db.recurringDao().update(rule.copy(nextDueEpochMs = due, lastGeneratedEpochMs = lastGen))
            }
        }
        return generated
    }

    suspend fun getSnapshot(): DatabaseSnapshot {
        return DatabaseSnapshot(
            accounts = db.accountDao().getAll(),
            categories = db.categoryDao().getAll(),
            transactions = db.transactionDao().getAll(),
            budgets = db.budgetDao().getAll(),
            goals = db.savingsGoalDao().getAll(),
            recurring = db.recurringDao().getAll()
        )
    }

    suspend fun restoreSnapshot(snapshot: DatabaseSnapshot) {
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.budgetDao().deleteAll()
            db.savingsGoalDao().deleteAll()
            db.recurringDao().deleteAll()
            db.accountDao().deleteAll()
            db.categoryDao().deleteAll()

            snapshot.accounts.forEach { db.accountDao().insert(it) }
            snapshot.categories.forEach { db.categoryDao().insert(it) }
            db.transactionDao().insertAll(snapshot.transactions)
            snapshot.budgets.forEach { db.budgetDao().insert(it) }
            snapshot.goals.forEach { db.savingsGoalDao().insert(it) }
            snapshot.recurring.forEach { db.recurringDao().insert(it) }
        }
    }

    companion object {
        fun advanceDueDate(epochMs: Long, frequency: String): Long {
            val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
            when (frequency) {
                RecurrenceFrequency.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
                RecurrenceFrequency.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                RecurrenceFrequency.MONTHLY -> cal.add(Calendar.MONTH, 1)
                RecurrenceFrequency.YEARLY -> cal.add(Calendar.YEAR, 1)
                else -> cal.add(Calendar.MONTH, 1)
            }
            return cal.timeInMillis
        }
    }
}

data class DatabaseSnapshot(
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val goals: List<SavingsGoalEntity>,
    val recurring: List<RecurringTransactionEntity>
)
