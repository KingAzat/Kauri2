package com.example.data.local

import java.util.Calendar
import java.util.Locale

object DefaultSeedData {
    fun currentYearMonth(offsetMonths: Int = 0): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, offsetMonths)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    suspend fun seedIfEmpty(db: KauriDatabase) {
        if (db.accountDao().count() > 0 || db.categoryDao().count() > 0) return
        seedDefaultAccountsAndCategories(db)
    }

    /**
     * Initializes default empty wallets (all balances at 0.0) and harmonized categories
     * with zero transactions, zero budgets, zero savings goals, and zero recurring items.
     */
    suspend fun seedDefaultAccountsAndCategories(db: KauriDatabase) {
        // Default wallets — all initialized at 0.0
        db.accountDao().insert(
            AccountEntity(
                name = "Espèces",
                kind = AccountKind.CASH,
                iconKey = "payments",
                colorHex = 0xFF0D8A82,
                initialBalance = 0.0,
                sortOrder = 0
            )
        )
        db.accountDao().insert(
            AccountEntity(
                name = "Wave",
                kind = AccountKind.WAVE,
                iconKey = "phone_android",
                colorHex = 0xFF2B82FF,
                initialBalance = 0.0,
                sortOrder = 1
            )
        )
        db.accountDao().insert(
            AccountEntity(
                name = "Orange Money",
                kind = AccountKind.ORANGE_MONEY,
                iconKey = "bolt",
                colorHex = 0xFFC47D22,
                initialBalance = 0.0,
                sortOrder = 2
            )
        )
        db.accountDao().insert(
            AccountEntity(
                name = "Banque",
                kind = AccountKind.BANK,
                iconKey = "account_balance",
                colorHex = 0xFF1553B8,
                initialBalance = 0.0,
                sortOrder = 3
            )
        )
        db.accountDao().insert(
            AccountEntity(
                name = "Épargne",
                kind = AccountKind.SAVINGS,
                iconKey = "savings",
                colorHex = 0xFF0EA5E9,
                initialBalance = 0.0,
                sortOrder = 4
            )
        )

        // Expense categories — harmonized sky-blue, ocean, indigo, lavender, rose-berry & slate palette
        db.categoryDao().insert(CategoryEntity(name = "Alimentation", type = TransactionType.EXPENSE, iconKey = "restaurant", colorHex = 0xFFC47D22, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Transport", type = TransactionType.EXPENSE, iconKey = "directions_car", colorHex = 0xFF1E6CE0, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Logement", type = TransactionType.EXPENSE, iconKey = "home", colorHex = 0xFF4F46E5, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Factures", type = TransactionType.EXPENSE, iconKey = "receipt_long", colorHex = 0xFF4B84A8, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Santé", type = TransactionType.EXPENSE, iconKey = "local_hospital", colorHex = 0xFFC8566D, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Shopping", type = TransactionType.EXPENSE, iconKey = "shopping_bag", colorHex = 0xFF9C7CE8, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Loisirs", type = TransactionType.EXPENSE, iconKey = "sports_esports", colorHex = 0xFF0EA5E9, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Abonnements", type = TransactionType.EXPENSE, iconKey = "subscriptions", colorHex = 0xFF7C83E8, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Famille", type = TransactionType.EXPENSE, iconKey = "group", colorHex = 0xFF38BDF8, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Autre dépense", type = TransactionType.EXPENSE, iconKey = "category", colorHex = 0xFF5B7596, isDefault = true))

        // Income categories — calm sea-teal, azure, and slate-cyan tones
        db.categoryDao().insert(CategoryEntity(name = "Salaire", type = TransactionType.INCOME, iconKey = "work", colorHex = 0xFF0D8A82, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Freelance", type = TransactionType.INCOME, iconKey = "laptop", colorHex = 0xFF2B82FF, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Bonus", type = TransactionType.INCOME, iconKey = "card_giftcard", colorHex = 0xFF3B82F6, isDefault = true))
        db.categoryDao().insert(CategoryEntity(name = "Autre revenu", type = TransactionType.INCOME, iconKey = "attach_money", colorHex = 0xFF4B84A8, isDefault = true))
    }
}
