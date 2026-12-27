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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.components.AmountText
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.MonthSelectorPill
import com.example.ui.components.TransactionItemCard
import com.example.ui.components.formatFriendlyDate
import com.example.ui.theme.KauriThemeExtras
import com.example.viewmodel.KauriUiState

@Composable
fun TransactionsScreen(
    state: KauriUiState,
    contentBottomPadding: PaddingValues,
    onShiftMonth: (Int) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDuplicateTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = KauriThemeExtras.colors
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") }
    var accountFilterId by remember { mutableStateOf<Long?>(null) }

    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accMap = remember(state.accounts) { state.accounts.associateBy { it.id } }

    val filtered by remember(state.monthTransactions, query, typeFilter, accountFilterId, catMap, accMap) {
        derivedStateOf {
            val q = query.trim().lowercase()
            state.monthTransactions.filter { tx ->
                val matchesType = typeFilter == "ALL" || tx.type == typeFilter
                val matchesAcc = accountFilterId == null || tx.accountId == accountFilterId || tx.toAccountId == accountFilterId
                val matchesQuery = q.isEmpty() ||
                    tx.title.lowercase().contains(q) ||
                    tx.note.lowercase().contains(q) ||
                    (catMap[tx.categoryId]?.name?.lowercase()?.contains(q) == true) ||
                    (accMap[tx.accountId]?.name?.lowercase()?.contains(q) == true)
                matchesType && matchesAcc && matchesQuery
            }
        }
    }

    val grouped by remember(filtered) {
        derivedStateOf {
            filtered.groupBy { formatFriendlyDate(it.dateEpochMs) }
        }
    }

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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Historique",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = onExportCsv,
                    modifier = Modifier.testTag("export_csv_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = "Exporter en CSV",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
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

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Rechercher une opération, note, compte…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Effacer")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = extras.glassSurface,
                    unfocusedContainerColor = extras.glassSurface
                ),
                modifier = Modifier.fillMaxWidth().testTag("transactions_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val types = listOf(
                    "ALL" to "Tout",
                    TransactionType.EXPENSE to "Dépenses",
                    TransactionType.INCOME to "Revenus",
                    TransactionType.TRANSFER to "Virements"
                )
                items(types) { (code, label) ->
                    FilterChip(
                        selected = typeFilter == code,
                        onClick = { typeFilter = code },
                        label = { Text(label) },
                        modifier = Modifier.testTag("filter_type_$code")
                    )
                }
                items(state.accounts.filter { !it.isArchived }, key = { "acc_${it.id}" }) { acc ->
                    FilterChip(
                        selected = accountFilterId == acc.id,
                        onClick = { accountFilterId = if (accountFilterId == acc.id) null else acc.id },
                        label = { Text(acc.name) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateBlock(
                    iconKey = "receipt_long",
                    title = "Aucune opération trouvée",
                    subtitle = "Modifiez vos filtres ou changez de mois."
                )
            }
        } else {
            grouped.forEach { (dateLabel, itemsForDay) ->
                val dayNet = itemsForDay.sumOf {
                    when (it.type) {
                        TransactionType.INCOME -> it.amount
                        TransactionType.EXPENSE -> -it.amount
                        else -> 0.0
                    }
                }
                item(key = "header_$dateLabel") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = extras.mutedText
                        )
                        if (dayNet != 0.0) {
                            AmountText(
                                amount = dayNet,
                                currency = state.currency,
                                discreet = state.prefs.discreetMode,
                                showSign = true,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (dayNet > 0) extras.income else extras.mutedText
                            )
                        }
                    }
                }
                items(itemsForDay, key = { it.id }) { tx ->
                    TransactionItemCard(
                        tx = tx,
                        category = catMap[tx.categoryId],
                        account = accMap[tx.accountId],
                        toAccount = accMap[tx.toAccountId],
                        currency = state.currency,
                        discreet = state.prefs.discreetMode,
                        onClick = { onEditTransaction(tx) },
                        onDuplicate = { onDuplicateTransaction(tx) },
                        onDelete = { onDeleteTransaction(tx.id) }
                    )
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
