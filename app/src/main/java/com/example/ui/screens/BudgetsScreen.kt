package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.RecurrenceFrequency
import com.example.data.local.RecurringTransactionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionType
import com.example.service.CurrencyFormatter
import com.example.service.FinancialHealthService
import com.example.ui.components.AmountText
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.GlassCard
import com.example.ui.components.IconBadge
import com.example.ui.components.MonthSelectorPill
import com.example.ui.components.formatFriendlyDate
import com.example.ui.theme.KauriThemeExtras
import com.example.viewmodel.KauriUiState
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun BudgetsScreen(
    state: KauriUiState,
    contentBottomPadding: PaddingValues,
    onShiftMonth: (Int) -> Unit,
    onSaveBudget: (Long, Double) -> Unit,
    onDeleteBudget: (com.example.data.local.BudgetEntity) -> Unit,
    onCarryOverBudgets: () -> Unit,
    onSaveGoal: (SavingsGoalEntity) -> Unit,
    onAdjustGoal: (SavingsGoalEntity, Double) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onSaveRecurring: (RecurringTransactionEntity) -> Unit,
    onToggleRecurring: (RecurringTransactionEntity) -> Unit,
    onExecuteRecurringNow: (RecurringTransactionEntity) -> Unit,
    onDeleteRecurring: (RecurringTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = KauriThemeExtras.colors
    var activeTab by remember { mutableIntStateOf(0) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showRecurringDialog by remember { mutableStateOf(false) }
    var adjustingGoal by remember { mutableStateOf<Pair<SavingsGoalEntity, Boolean>?>(null) }

    val tabs = listOf("Budgets", "Objectifs", "Récurrents")
    val expenseCategories = state.categories.filter { it.type == TransactionType.EXPENSE }
    val accMap = state.accounts.associateBy { it.id }
    val catMap = state.categories.associateBy { it.id }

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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Planification",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = {
                        when (activeTab) {
                            0 -> showBudgetDialog = true
                            1 -> showGoalDialog = true
                            else -> showRecurringDialog = true
                        }
                    },
                    modifier = Modifier.testTag("budgets_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Ajouter", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, title ->
                    SegmentedButton(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("plan_tab_$index")
                    ) {
                        Text(title, maxLines = 1)
                    }
                }
            }
        }

        when (activeTab) {
            // ===== BUDGETS TAB =====
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonthSelectorPill(
                            yearMonth = state.selectedYearMonth,
                            onPrevious = { onShiftMonth(-1) },
                            onNext = { onShiftMonth(1) }
                        )
                        TextButton(
                            onClick = onCarryOverBudgets,
                            modifier = Modifier.testTag("carry_over_budgets_button")
                        ) {
                            Icon(Icons.Rounded.AutoMode, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                            Text("Reconduire")
                        }
                    }
                }

                if (state.budgetProgress.isNotEmpty()) {
                    val totalLimit = state.budgetProgress.sumOf { it.budget.limitAmount }
                    val totalSpent = state.budgetProgress.sumOf { it.spent }
                    val totalRatio = if (totalLimit > 0) (totalSpent / totalLimit).toFloat() else 0f
                    val color = when {
                        totalRatio >= 1f -> extras.danger
                        totalRatio >= 0.8f -> extras.warning
                        else -> extras.income
                    }
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Total des budgets du mois", style = MaterialTheme.typography.labelLarge, color = extras.mutedText)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                AmountText(
                                    amount = totalSpent,
                                    currency = state.currency,
                                    discreet = state.prefs.discreetMode,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = color
                                )
                                AmountText(
                                    amount = totalLimit,
                                    currency = state.currency,
                                    discreet = state.prefs.discreetMode,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extras.mutedText
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { totalRatio.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                                color = color,
                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                    items(state.budgetProgress, key = { it.budget.id }) { bp ->
                        val barColor = when {
                            bp.ratio >= 1f -> extras.danger
                            bp.ratio >= 0.8f -> extras.warning
                            else -> extras.income
                        }
                        val statusText = when {
                            bp.ratio >= 1f -> "Dépassé"
                            bp.ratio >= 0.8f -> "Attention"
                            else -> "Serein"
                        }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(
                                    iconKey = bp.category?.iconKey ?: "category",
                                    colorHex = bp.category?.colorHex ?: 0xFF1E6CE0,
                                    size = 42.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bp.category?.name ?: "Catégorie",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$statusText • ${(bp.ratio * 100f).roundToInt()} %",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = barColor
                                    )
                                }
                                IconButton(onClick = { onDeleteBudget(bp.budget) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer le budget", tint = extras.mutedText)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { bp.ratio.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = "Dépensé : ${CurrencyFormatter.format(bp.spent, state.currency, discreet = state.prefs.discreetMode)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.mutedText
                                )
                                Text(
                                    text = "Plafond : ${CurrencyFormatter.format(bp.budget.limitAmount, state.currency, discreet = state.prefs.discreetMode)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                } else {
                    item {
                        EmptyStateBlock(
                            iconKey = "receipt_long",
                            title = "Aucun budget ce mois-ci",
                            subtitle = "Fixez un plafond par catégorie ou reconduisez le mois précédent."
                        )
                    }
                }
            }

            // ===== SAVINGS GOALS TAB =====
            1 -> {
                if (state.savingsGoals.isEmpty()) {
                    item {
                        EmptyStateBlock(
                            iconKey = "savings",
                            title = "Aucun objectif d'épargne",
                            subtitle = "Créez une cagnotte (urgence, voyage, projet) pour suivre vos progrès."
                        )
                    }
                } else {
                    items(state.savingsGoals, key = { it.id }) { goal ->
                        val ratio = if (goal.targetAmount > 0.0) (goal.currentAmount / goal.targetAmount).toFloat() else 0f
                        val recommended = FinancialHealthService.recommendedMonthlySaving(goal)
                        val goalColor = Color(goal.colorHex)

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(iconKey = goal.iconKey, colorHex = goal.colorHex, size = 44.dp, iconSize = 22.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(goal.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "${(ratio * 100f).roundToInt()} % atteint",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = goalColor
                                    )
                                }
                                IconButton(onClick = { onDeleteGoal(goal) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = extras.mutedText)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { ratio.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape),
                                color = goalColor,
                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                AmountText(
                                    amount = goal.currentAmount,
                                    currency = state.currency,
                                    discreet = state.prefs.discreetMode,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                AmountText(
                                    amount = goal.targetAmount,
                                    currency = state.currency,
                                    discreet = state.prefs.discreetMode,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.mutedText
                                )
                            }
                            if (recommended != null && recommended > 0.0) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Recommandé : ${CurrencyFormatter.format(recommended, state.currency, discreet = state.prefs.discreetMode)} / mois",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.accent
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { adjustingGoal = goal to false },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Retirer")
                                }
                                Button(
                                    onClick = { adjustingGoal = goal to true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Déposer")
                                }
                            }
                        }
                    }
                }
            }

            // ===== RECURRING TAB =====
            else -> {
                if (state.recurringItems.isEmpty()) {
                    item {
                        EmptyStateBlock(
                            iconKey = "subscriptions",
                            title = "Aucune opération récurrente",
                            subtitle = "Automatisez votre loyer, salaire et abonnements mensuels."
                        )
                    }
                } else {
                    items(state.recurringItems, key = { it.id }) { item ->
                        val cat = catMap[item.categoryId]
                        val acc = accMap[item.accountId]
                        val freqLabel = when (item.frequency) {
                            RecurrenceFrequency.DAILY -> "Quotidien"
                            RecurrenceFrequency.WEEKLY -> "Hebdomadaire"
                            RecurrenceFrequency.MONTHLY -> "Mensuel"
                            else -> "Annuel"
                        }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(
                                    iconKey = cat?.iconKey ?: "subscriptions",
                                    colorHex = cat?.colorHex ?: 0xFF5B7596,
                                    size = 42.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "$freqLabel • ${acc?.name ?: "Compte"} • Prochaine : ${formatFriendlyDate(item.nextDueEpochMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extras.mutedText
                                    )
                                }
                                AmountText(
                                    amount = if (item.type == TransactionType.EXPENSE) -item.amount else item.amount,
                                    currency = state.currency,
                                    discreet = state.prefs.discreetMode,
                                    showSign = true,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (item.type == TransactionType.INCOME) extras.income else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = item.active,
                                        onCheckedChange = { onToggleRecurring(item) }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (item.active) "Actif" else "En pause", style = MaterialTheme.typography.labelMedium)
                                }
                                Row {
                                    TextButton(onClick = { onExecuteRecurringNow(item) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Text("Exécuter")
                                    }
                                    IconButton(onClick = { onDeleteRecurring(item) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = extras.mutedText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        AddBudgetDialog(
            categories = expenseCategories,
            currencySymbol = state.currency.symbol,
            onDismiss = { showBudgetDialog = false },
            onConfirm = { catId, limit ->
                onSaveBudget(catId, limit)
                showBudgetDialog = false
            }
        )
    }

    if (showGoalDialog) {
        AddGoalDialog(
            currencySymbol = state.currency.symbol,
            onDismiss = { showGoalDialog = false },
            onConfirm = { goal ->
                onSaveGoal(goal)
                showGoalDialog = false
            }
        )
    }

    adjustingGoal?.let { (goal, isDeposit) ->
        AdjustGoalDialog(
            goal = goal,
            isDeposit = isDeposit,
            currency = state.currency,
            onDismiss = { adjustingGoal = null },
            onConfirm = { amount ->
                onAdjustGoal(goal, if (isDeposit) amount else -amount)
                adjustingGoal = null
            }
        )
    }

    if (showRecurringDialog) {
        AddRecurringDialog(
            state = state,
            onDismiss = { showRecurringDialog = false },
            onConfirm = { item ->
                onSaveRecurring(item)
                showRecurringDialog = false
            }
        )
    }
}

@Composable
private fun AddBudgetDialog(
    categories: List<CategoryEntity>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (Long, Double) -> Unit
) {
    var selectedCatId by remember { mutableStateOf(categories.firstOrNull()?.id) }
    var amountText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouveau budget mensuel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Catégorie", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Plafond mensuel ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.replace(",", ".").replace(" ", "").toDoubleOrNull() ?: 0.0
                    val catId = selectedCatId ?: return@Button
                    if (amount > 0) onConfirm(catId, amount)
                }
            ) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun AddGoalDialog(
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (SavingsGoalEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var initial by remember { mutableStateOf("0") }
    var months by remember { mutableStateOf("6") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvel objectif d'épargne") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom de la cagnotte") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Objectif ($currencySymbol)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = initial, onValueChange = { initial = it }, label = { Text("Montant initial ($currencySymbol)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = months, onValueChange = { months = it }, label = { Text("Horizon (en mois)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val t = target.replace(",", ".").toDoubleOrNull() ?: return@Button
                    val init = initial.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val m = months.toIntOrNull()?.coerceAtLeast(1) ?: 6
                    val cal = Calendar.getInstance().apply { add(Calendar.MONTH, m) }
                    if (name.isNotBlank() && t > 0) {
                        onConfirm(
                            SavingsGoalEntity(
                                name = name.trim(),
                                targetAmount = t,
                                currentAmount = init,
                                targetDateEpochMs = cal.timeInMillis,
                                iconKey = "savings",
                                colorHex = 0xFF1E6CE0
                            )
                        )
                    }
                }
            ) { Text("Créer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun AdjustGoalDialog(
    goal: SavingsGoalEntity,
    isDeposit: Boolean,
    currency: com.example.service.KauriCurrency,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isDeposit) "Déposer sur ${goal.name}" else "Retirer de ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Montant (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(currency.quickIncrements) { inc ->
                        FilterChip(
                            selected = false,
                            onClick = { text = inc.toString() },
                            label = { Text("+${CurrencyFormatter.format(inc.toDouble(), currency, compact = true)}") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v = text.replace(",", ".").toDoubleOrNull() ?: return@Button
                    if (v > 0) onConfirm(v)
                }
            ) { Text(if (isDeposit) "Déposer" else "Retirer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun AddRecurringDialog(
    state: KauriUiState,
    onDismiss: () -> Unit,
    onConfirm: (RecurringTransactionEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var freq by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    val activeAccounts = state.accounts.filter { !it.isArchived }
    var selectedAccId by remember { mutableStateOf(activeAccounts.firstOrNull()?.id) }
    val cats = state.categories.filter { it.type == type }
    var selectedCatId by remember { mutableStateOf(cats.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle opération récurrente") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == TransactionType.EXPENSE, onClick = { type = TransactionType.EXPENSE }, label = { Text("Dépense") })
                    FilterChip(selected = type == TransactionType.INCOME, onClick = { type = TransactionType.INCOME }, label = { Text("Revenu") })
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Libellé (ex: Loyer, Salaire)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Montant (${state.currency.symbol})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf(
                            RecurrenceFrequency.DAILY to "Jour",
                            RecurrenceFrequency.WEEKLY to "Semaine",
                            RecurrenceFrequency.MONTHLY to "Mois",
                            RecurrenceFrequency.YEARLY to "An"
                        )
                    ) { (code, label) ->
                        FilterChip(selected = freq == code, onClick = { freq = code }, label = { Text(label) })
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(activeAccounts, key = { it.id }) { acc ->
                        FilterChip(selected = selectedAccId == acc.id, onClick = { selectedAccId = acc.id }, label = { Text(acc.name) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.replace(",", ".").toDoubleOrNull() ?: return@Button
                    val accId = selectedAccId ?: return@Button
                    if (title.isNotBlank() && amt > 0) {
                        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                        onConfirm(
                            RecurringTransactionEntity(
                                title = title.trim(),
                                type = type,
                                amount = amt,
                                categoryId = selectedCatId ?: cats.firstOrNull()?.id,
                                accountId = accId,
                                frequency = freq,
                                nextDueEpochMs = cal.timeInMillis
                            )
                        )
                    }
                }
            ) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
