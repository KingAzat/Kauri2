package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DefaultSeedData
import com.example.data.local.KauriDatabase
import com.example.data.local.KauriPreferences
import com.example.data.local.KauriRepository
import com.example.data.local.RecurringTransactionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.UserPreferences
import com.example.service.AccountBalance
import com.example.service.AiTestResult
import com.example.service.BackupExportService
import com.example.service.BalanceTrendPoint
import com.example.service.BudgetProgress
import com.example.service.CategorySlice
import com.example.service.CurrencyFormatter
import com.example.service.FinancialHealthService
import com.example.service.GeminiVoiceAiService
import com.example.service.HealthScoreBreakdown
import com.example.service.KauriCurrency
import com.example.service.MonthlyFlowPoint
import com.example.service.NotificationHelper
import com.example.service.ParsedVoiceDraft
import com.example.service.VoiceParseResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

data class KauriUiState(
    val isReady: Boolean = false,
    val selectedYearMonth: String = DefaultSeedData.currentYearMonth(0),
    val prefs: UserPreferences = UserPreferences(),
    val currency: KauriCurrency = KauriCurrency.XOF,
    val accounts: List<AccountEntity> = emptyList(),
    val accountBalances: List<AccountBalance> = emptyList(),
    val totalNetBalance: Double = 0.0,
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val monthTransactions: List<TransactionEntity> = emptyList(),
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val budgetProgress: List<BudgetProgress> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val recurringItems: List<RecurringTransactionEntity> = emptyList(),
    val expenseSlices: List<CategorySlice> = emptyList(),
    val incomeSlices: List<CategorySlice> = emptyList(),
    val sixMonthSeries: List<MonthlyFlowPoint> = emptyList(),
    val balanceEvolution: List<BalanceTrendPoint> = emptyList(),
    val healthScore: HealthScoreBreakdown = HealthScoreBreakdown(
        score = 0,
        gradeLabel = "—",
        savingsRate = 0f,
        budgetAdherenceScore = 0,
        savingsRateScore = 0,
        emergencyScore = 0,
        goalMomentumScore = 0,
        projectedEndOfMonthExpense = 0.0,
        projectedEndOfMonthNet = 0.0,
        advice = ""
    )
)

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data object Analyzing : VoiceUiState
    data class Review(
        val transcript: String,
        val drafts: List<ParsedVoiceDraft>,
        val usedAi: Boolean,
        val statusNote: String?
    ) : VoiceUiState

    data class Error(val message: String) : VoiceUiState
}

sealed interface AiTestUiState {
    data object Idle : AiTestUiState
    data object Testing : AiTestUiState
    data class Success(val message: String) : AiTestUiState
    data class Error(val message: String) : AiTestUiState
}

private data class RawDataBundle(
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val goals: List<SavingsGoalEntity>,
    val recurring: List<RecurringTransactionEntity>
)

class KauriViewModel(application: Application) : AndroidViewModel(application) {
    private val db = KauriDatabase.getInstance(application)
    val repository = KauriRepository(db)
    private val preferences = KauriPreferences(application)
    private val aiService = GeminiVoiceAiService()

    private val _selectedYearMonth = MutableStateFlow(DefaultSeedData.currentYearMonth(0))
    private val _isSeeded = MutableStateFlow(false)
    private val _voiceState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _aiTestState = MutableStateFlow<AiTestUiState>(AiTestUiState.Idle)
    val aiTestState: StateFlow<AiTestUiState> = _aiTestState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val rawDataFlow = combine(
        repository.accounts,
        repository.categories,
        repository.transactions,
        repository.budgets,
        repository.savingsGoals
    ) { accounts, categories, txs, budgets, goals ->
        RawDataBundle(accounts, categories, txs, budgets, goals, emptyList())
    }.combine(repository.recurringItems) { bundle, recurring ->
        bundle.copy(recurring = recurring)
    }

    val uiState: StateFlow<KauriUiState> = combine(
        rawDataFlow,
        preferences.preferencesFlow,
        _selectedYearMonth,
        _isSeeded
    ) { bundle, prefs, ym, seeded ->
        val currency = KauriCurrency.fromCode(prefs.currencyCode)
        val balances = FinancialHealthService.computeAccountBalances(bundle.accounts, bundle.transactions)
        val totalBalance = balances.filter { !it.account.isArchived }.sumOf { it.balance }
        val monthTxs = bundle.transactions.filter { FinancialHealthService.yearMonthOf(it.dateEpochMs) == ym }
        val monthIncome = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val monthExpense = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val budgetProgress = FinancialHealthService.computeBudgetProgress(
            bundle.budgets, bundle.transactions, bundle.categories, ym
        )
        val expenseSlices = FinancialHealthService.computeCategorySlices(
            bundle.transactions, bundle.categories, ym, TransactionType.EXPENSE
        )
        val incomeSlices = FinancialHealthService.computeCategorySlices(
            bundle.transactions, bundle.categories, ym, TransactionType.INCOME
        )
        val sixMonths = FinancialHealthService.computeSixMonthSeries(bundle.transactions, ym)
        val balanceEvolution = FinancialHealthService.computeBalanceEvolution(balances, sixMonths)
        val health = FinancialHealthService.computeHealthScore(
            monthIncome = monthIncome,
            monthExpense = monthExpense,
            totalLiquidBalance = totalBalance,
            budgetProgress = budgetProgress,
            goals = bundle.goals,
            yearMonth = ym
        )

        KauriUiState(
            isReady = seeded,
            selectedYearMonth = ym,
            prefs = prefs,
            currency = currency,
            accounts = bundle.accounts,
            accountBalances = balances,
            totalNetBalance = totalBalance,
            categories = bundle.categories,
            transactions = bundle.transactions,
            monthTransactions = monthTxs,
            monthIncome = monthIncome,
            monthExpense = monthExpense,
            budgetProgress = budgetProgress,
            savingsGoals = bundle.goals,
            recurringItems = bundle.recurring,
            expenseSlices = expenseSlices,
            incomeSlices = incomeSlices,
            sixMonthSeries = sixMonths,
            balanceEvolution = balanceEvolution,
            healthScore = health
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KauriUiState()
    )

    init {
        viewModelScope.launch {
            NotificationHelper.ensureChannels(getApplication())
            repository.ensureSeeded()
            val prefs = preferences.preferencesFlow.first()
            NotificationHelper.scheduleDailyReminder(
                getApplication(),
                prefs.dailyReminderEnabled,
                prefs.dailyReminderHour,
                prefs.dailyReminderMinute
            )
            val generated = repository.catchUpRecurringTransactions()
            _isSeeded.value = true
            if (generated > 0) {
                emitMessage("$generated opération(s) récurrente(s) générée(s) automatiquement.")
                val snapshot = repository.getSnapshot()
                snapshot.transactions
                    .filter { it.source == "RECURRING" && it.type == TransactionType.EXPENSE && it.categoryId != null }
                    .map { it.categoryId!! to FinancialHealthService.yearMonthOf(it.dateEpochMs) }
                    .distinct()
                    .forEach { (catId, ym) -> checkBudgetAlerts(catId, ym) }
            }
        }
    }

    fun reportMessage(msg: String) = emitMessage(msg)

    private fun emitMessage(msg: String) {
        _events.tryEmit(msg)
    }

    fun shiftMonth(delta: Int) {
        _selectedYearMonth.value = FinancialHealthService.shiftYearMonth(_selectedYearMonth.value, delta)
    }

    // Transactions
    fun saveTransaction(tx: TransactionEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTransaction(tx)
            if (tx.type == TransactionType.EXPENSE && tx.categoryId != null) {
                checkBudgetAlerts(tx.categoryId, FinancialHealthService.yearMonthOf(tx.dateEpochMs))
            }
            emitMessage(if (tx.id == 0L) "Opération enregistrée" else "Opération mise à jour")
            onDone()
        }
    }

    fun duplicateTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.duplicateTransaction(tx)
            if (tx.type == TransactionType.EXPENSE && tx.categoryId != null) {
                checkBudgetAlerts(tx.categoryId, FinancialHealthService.yearMonthOf(System.currentTimeMillis()))
            }
            emitMessage("Opération dupliquée")
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            emitMessage("Opération supprimée")
        }
    }

    fun attachReceipt(sourceUri: Uri, onSaved: (String?) -> Unit) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                BackupExportService.copyReceiptToInternalStorage(getApplication(), sourceUri)
            }
            onSaved(savedPath)
        }
    }

    private suspend fun checkBudgetAlerts(categoryId: Long, yearMonth: String) {
        val prefs = preferences.preferencesFlow.first()
        if (!prefs.budgetAlertsEnabled) return
        val currency = KauriCurrency.fromCode(prefs.currencyCode)
        val snapshot = repository.getSnapshot()
        val budget = snapshot.budgets.firstOrNull { it.categoryId == categoryId && it.yearMonth == yearMonth } ?: return
        if (budget.limitAmount <= 0.0) return

        val spent = snapshot.transactions
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.categoryId == categoryId &&
                    FinancialHealthService.yearMonthOf(it.dateEpochMs) == yearMonth
            }
            .sumOf { it.amount }
        val ratio = spent / budget.limitAmount
        val percent = (ratio * 100.0).roundToInt()
        val catName = snapshot.categories.firstOrNull { it.id == categoryId }?.name ?: "Catégorie"

        if (ratio >= 1.0 && !budget.alerted100) {
            NotificationHelper.showBudgetAlert(
                context = getApplication(),
                categoryName = catName,
                percent = percent,
                spentFormatted = CurrencyFormatter.format(spent, currency),
                limitFormatted = CurrencyFormatter.format(budget.limitAmount, currency),
                notificationId = (budget.id * 10 + 2).toInt()
            )
            repository.updateBudgetAlertFlags(budget.copy(alerted80 = true, alerted100 = true))
        } else if (ratio >= 0.8 && !budget.alerted80) {
            NotificationHelper.showBudgetAlert(
                context = getApplication(),
                categoryName = catName,
                percent = percent,
                spentFormatted = CurrencyFormatter.format(spent, currency),
                limitFormatted = CurrencyFormatter.format(budget.limitAmount, currency),
                notificationId = (budget.id * 10 + 1).toInt()
            )
            repository.updateBudgetAlertFlags(budget.copy(alerted80 = true))
        }
    }

    // Accounts
    fun saveAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.saveAccount(account)
            emitMessage("Compte enregistré")
        }
    }

    fun toggleArchiveAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.saveAccount(account.copy(isArchived = !account.isArchived))
            emitMessage(if (account.isArchived) "Compte restauré" else "Compte archivé")
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            emitMessage("Compte supprimé")
        }
    }

    // Categories
    fun saveCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.saveCategory(category)
            emitMessage("Catégorie enregistrée")
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            emitMessage("Catégorie supprimée")
        }
    }

    // Budgets
    fun saveBudget(categoryId: Long, limitAmount: Double, yearMonth: String = _selectedYearMonth.value) {
        viewModelScope.launch {
            repository.saveBudget(BudgetEntity(categoryId = categoryId, yearMonth = yearMonth, limitAmount = limitAmount))
            emitMessage("Budget enregistré")
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
            emitMessage("Budget supprimé")
        }
    }

    fun carryOverPreviousBudgets() {
        viewModelScope.launch {
            val current = _selectedYearMonth.value
            val prev = FinancialHealthService.shiftYearMonth(current, -1)
            val count = repository.carryOverBudgets(prev, current)
            emitMessage(
                if (count > 0) "$count budget(s) reconduit(s) depuis le mois précédent"
                else "Aucun nouveau budget à reconduire"
            )
        }
    }

    // Savings Goals
    fun saveGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.saveGoal(goal)
            emitMessage("Objectif enregistré")
        }
    }

    fun adjustGoal(goal: SavingsGoalEntity, delta: Double) {
        viewModelScope.launch {
            repository.adjustGoalAmount(goal, delta)
            emitMessage(if (delta >= 0) "Dépôt ajouté à ${goal.name}" else "Retrait effectué sur ${goal.name}")
        }
    }

    fun deleteGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
            emitMessage("Objectif supprimé")
        }
    }

    // Recurring
    fun saveRecurring(item: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.saveRecurring(item)
            emitMessage("Récurrence enregistrée")
        }
    }

    fun toggleRecurring(item: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.saveRecurring(item.copy(active = !item.active))
        }
    }

    fun executeRecurringNow(item: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.executeRecurringNow(item)
            if (item.type == TransactionType.EXPENSE && item.categoryId != null) {
                checkBudgetAlerts(item.categoryId, FinancialHealthService.yearMonthOf(System.currentTimeMillis()))
            }
            emitMessage("« ${item.title} » comptabilisé")
        }
    }

    fun deleteRecurring(item: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.deleteRecurring(item)
            emitMessage("Récurrence supprimée")
        }
    }

    // Voice & AI Parsing
    fun resetVoiceState() {
        _voiceState.value = VoiceUiState.Idle
    }

    fun parseVoiceText(text: String, forceLocal: Boolean = false) {
        viewModelScope.launch {
            _voiceState.value = VoiceUiState.Analyzing
            val state = uiState.value
            val result = aiService.parseText(
                text = text,
                accounts = state.accounts,
                categories = state.categories,
                currencyCode = state.currency.code,
                preferAi = state.prefs.preferAiVoice && !forceLocal
            )
            applyVoiceResult(result)
        }
    }

    fun parseVoiceAudio(audioFile: File) {
        viewModelScope.launch {
            _voiceState.value = VoiceUiState.Analyzing
            val state = uiState.value
            val result = withContext(Dispatchers.IO) {
                aiService.parseAudio(
                    audioFile = audioFile,
                    accounts = state.accounts,
                    categories = state.categories,
                    currencyCode = state.currency.code
                )
            }
            audioFile.delete()
            applyVoiceResult(result)
        }
    }

    private fun applyVoiceResult(result: VoiceParseResult) {
        _voiceState.value = when (result) {
            is VoiceParseResult.Success -> VoiceUiState.Review(
                transcript = result.transcript,
                drafts = result.drafts,
                usedAi = result.usedAi,
                statusNote = result.statusNote
            )
            is VoiceParseResult.Error -> VoiceUiState.Error(result.message)
        }
    }

    fun toggleVoiceDraft(index: Int) {
        val current = _voiceState.value as? VoiceUiState.Review ?: return
        val updated = current.drafts.mapIndexed { i, d -> if (i == index) d.copy(selected = !d.selected) else d }
        _voiceState.value = current.copy(drafts = updated)
    }

    fun commitVoiceDrafts(onDone: () -> Unit) {
        val current = _voiceState.value as? VoiceUiState.Review ?: return
        val selected = current.drafts.filter { it.selected && it.amount > 0.0 }
        if (selected.isEmpty()) return
        val defaultAccountId = uiState.value.accounts.firstOrNull { !it.isArchived }?.id
        if (defaultAccountId == null) {
            emitMessage("Créez d'abord un compte actif pour enregistrer cette opération.")
            return
        }

        viewModelScope.launch {
            val entities = selected.map { draft ->
                TransactionEntity(
                    title = draft.title,
                    type = draft.type,
                    amount = draft.amount,
                    categoryId = draft.categoryId,
                    accountId = draft.accountId ?: defaultAccountId,
                    toAccountId = draft.toAccountId,
                    dateEpochMs = draft.dateEpochMs,
                    note = draft.note,
                    source = if (draft.engine == "AI") "VOICE_AI" else "VOICE_LOCAL"
                )
            }
            repository.saveTransactions(entities)
            entities.filter { it.type == TransactionType.EXPENSE && it.categoryId != null }
                .map { it.categoryId!! to FinancialHealthService.yearMonthOf(it.dateEpochMs) }
                .distinct()
                .forEach { (catId, ym) -> checkBudgetAlerts(catId, ym) }

            emitMessage("${entities.size} opération(s) ajoutée(s)")
            _voiceState.value = VoiceUiState.Idle
            onDone()
        }
    }

    fun testAiConnection() {
        viewModelScope.launch {
            _aiTestState.value = AiTestUiState.Testing
            _aiTestState.value = when (val res = aiService.testConnection()) {
                is AiTestResult.Connected -> AiTestUiState.Success(res.message)
                is AiTestResult.Failed -> AiTestUiState.Error(res.message)
            }
        }
    }

    // Preferences
    fun setCurrency(code: String) = viewModelScope.launch { preferences.setCurrency(code) }
    fun setDiscreetMode(enabled: Boolean) = viewModelScope.launch { preferences.setDiscreetMode(enabled) }
    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch { preferences.setBiometricLock(enabled) }
    fun setBudgetAlerts(enabled: Boolean) = viewModelScope.launch { preferences.setBudgetAlerts(enabled) }
    fun setThemeMode(mode: String) = viewModelScope.launch { preferences.setThemeMode(mode) }
    fun setReduceTransparency(reduce: Boolean) = viewModelScope.launch { preferences.setReduceTransparency(reduce) }
    fun setPreferAiVoice(prefer: Boolean) = viewModelScope.launch { preferences.setPreferAiVoice(prefer) }

    fun setDailyReminder(enabled: Boolean, hour: Int? = null, minute: Int? = null) {
        viewModelScope.launch {
            val current = uiState.value.prefs
            val h = hour ?: current.dailyReminderHour
            val m = minute ?: current.dailyReminderMinute
            preferences.setDailyReminder(enabled, h, m)
            NotificationHelper.scheduleDailyReminder(getApplication(), enabled, h, m)
            emitMessage(if (enabled) "Rappel quotidien activé (${String.format("%02d:%02d", h, m)})" else "Rappel quotidien désactivé")
        }
    }

    fun sendTestNotification() {
        val sent = NotificationHelper.showTestNotification(getApplication())
        if (sent) {
            emitMessage("Notification test envoyée")
        } else {
            emitMessage("Notifications bloquées. Autorisez-les dans les réglages Android.")
        }
    }

    // Backup / Export
    fun exportCsv() {
        viewModelScope.launch {
            val snapshot = repository.getSnapshot()
            val res = withContext(Dispatchers.IO) {
                BackupExportService.exportCsvAndShare(getApplication(), snapshot, uiState.value.currency)
            }
            res.onSuccess { emitMessage("Export CSV prêt : $it") }
                .onFailure { emitMessage("Erreur d'export CSV : ${it.localizedMessage}") }
        }
    }

    fun exportJsonBackup() {
        viewModelScope.launch {
            val snapshot = repository.getSnapshot()
            val res = withContext(Dispatchers.IO) {
                BackupExportService.exportJsonBackupAndShare(getApplication(), snapshot, uiState.value.currency.code)
            }
            res.onSuccess { emitMessage("Sauvegarde JSON prête : $it") }
                .onFailure { emitMessage("Erreur de sauvegarde : ${it.localizedMessage}") }
        }
    }

    fun importJsonBackup(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                BackupExportService.parseJsonBackup(getApplication(), uri)
            }
            parsed.onSuccess { snapshot ->
                repository.restoreSnapshot(snapshot)
                emitMessage("Sauvegarde restaurée (${snapshot.transactions.size} opérations)")
            }.onFailure {
                emitMessage("Fichier invalide : ${it.localizedMessage}")
            }
        }
    }

    fun resetToEmptyDefaults() {
        viewModelScope.launch {
            repository.resetToEmptyDefaults()
            emitMessage("Soldes et opérations réinitialisés à 0")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            emitMessage("Toutes les données locales ont été effacées")
        }
    }
}
