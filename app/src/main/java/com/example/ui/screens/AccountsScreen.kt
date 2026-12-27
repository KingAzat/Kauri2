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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.AccountKind
import com.example.ui.components.AmountText
import com.example.ui.components.GlassCard
import com.example.ui.components.IconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.KauriThemeExtras
import com.example.viewmodel.KauriUiState

@Composable
fun AccountsScreen(
    state: KauriUiState,
    contentBottomPadding: PaddingValues,
    onSaveAccount: (AccountEntity) -> Unit,
    onToggleArchive: (AccountEntity) -> Unit,
    onOpenTransfer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = KauriThemeExtras.colors
    var showAddDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }

    val active = state.accountBalances.filter { !it.account.isArchived }
    val archived = state.accountBalances.filter { it.account.isArchived }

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
                    text = "Comptes",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_account_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Ajouter un compte", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Net Worth Summary Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Patrimoine liquide total", style = MaterialTheme.typography.labelLarge, color = extras.mutedText)
                Spacer(Modifier.height(6.dp))
                AmountText(
                    amount = state.totalNetBalance,
                    currency = state.currency,
                    discreet = state.prefs.discreetMode,
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onOpenTransfer, modifier = Modifier.weight(1f).testTag("accounts_transfer_button")) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Virement")
                    }
                    OutlinedButton(onClick = { showAddDialog = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Nouveau")
                    }
                }
            }
        }

        // Shortcut to Settings, Notifications & AI
        item {
            GlassCard(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth().testTag("open_settings_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(iconKey = "work", colorHex = 0xFF1E6CE0, size = 44.dp, iconSize = 22.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Réglages, Notifications & IA",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Devise (${state.currency.code}), biométrie, Gemini IA, export CSV/JSON",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.mutedText
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = extras.mutedText)
                }
            }
        }

        item {
            SectionHeader(title = "Portefeuilles actifs (${active.size})")
        }

        items(active, key = { it.account.id }) { ab ->
            GlassCard(
                onClick = { editingAccount = ab.account },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(iconKey = ab.account.iconKey, colorHex = ab.account.colorHex, size = 46.dp, iconSize = 24.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ab.account.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(accountKindLabel(ab.account.kind), style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                    }
                    AmountText(
                        amount = ab.balance,
                        currency = state.currency,
                        discreet = state.prefs.discreetMode,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = { onToggleArchive(ab.account) }) {
                        Icon(Icons.Rounded.Archive, contentDescription = "Archiver le compte", tint = extras.mutedText)
                    }
                }
            }
        }

        if (archived.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                SectionHeader(title = "Comptes archivés (${archived.size})")
            }
            items(archived, key = { it.account.id }) { ab ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(iconKey = ab.account.iconKey, colorHex = 0xFF5B7596, size = 42.dp, iconSize = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ab.account.name, style = MaterialTheme.typography.titleMedium, color = extras.mutedText)
                            AmountText(
                                amount = ab.balance,
                                currency = state.currency,
                                discreet = state.prefs.discreetMode,
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.mutedText
                            )
                        }
                        IconButton(onClick = { onToggleArchive(ab.account) }) {
                            Icon(Icons.Rounded.Unarchive, contentDescription = "Restaurer le compte", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingAccount != null) {
        AccountEditorDialog(
            existing = editingAccount,
            currencySymbol = state.currency.symbol,
            onDismiss = {
                showAddDialog = false
                editingAccount = null
            },
            onConfirm = { acc ->
                onSaveAccount(acc)
                showAddDialog = false
                editingAccount = null
            }
        )
    }
}

private fun accountKindLabel(kind: String): String = when (kind) {
    AccountKind.CASH -> "Espèces"
    AccountKind.WAVE -> "Mobile Money • Wave"
    AccountKind.ORANGE_MONEY -> "Mobile Money • Orange"
    AccountKind.MTN_MOMO -> "Mobile Money • MTN"
    AccountKind.BANK -> "Compte bancaire"
    AccountKind.CARD -> "Carte bancaire"
    AccountKind.SAVINGS -> "Épargne"
    else -> "Compte"
}

@Composable
private fun AccountEditorDialog(
    existing: AccountEntity?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (AccountEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var kind by remember { mutableStateOf(existing?.kind ?: AccountKind.WAVE) }
    var initialText by remember { mutableStateOf(existing?.initialBalance?.toLong()?.toString() ?: "0") }

    val kinds = listOf(
        AccountKind.CASH to ("Espèces" to ("payments" to 0xFF0D8A82L)),
        AccountKind.WAVE to ("Wave" to ("phone_android" to 0xFF2B82FFL)),
        AccountKind.ORANGE_MONEY to ("Orange" to ("bolt" to 0xFFC47D22L)),
        AccountKind.MTN_MOMO to ("MTN" to ("phone_android" to 0xFF4B84A8L)),
        AccountKind.BANK to ("Banque" to ("account_balance" to 0xFF1553B8L)),
        AccountKind.CARD to ("Carte" to ("credit_card" to 0xFF7C83E8L)),
        AccountKind.SAVINGS to ("Épargne" to ("savings" to 0xFF0EA5E9L))
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nouveau compte" else "Modifier le compte") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom du compte") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(kinds) { (code, meta) ->
                        FilterChip(
                            selected = kind == code,
                            onClick = { kind = code },
                            label = { Text(meta.first) }
                        )
                    }
                }
                OutlinedTextField(
                    value = initialText,
                    onValueChange = { initialText = it },
                    label = { Text("Solde initial ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = kinds.firstOrNull { it.first == kind }?.second?.second ?: ("wallet" to 0xFF1E6CE0L)
                    val initBal = initialText.replace(",", ".").replace(" ", "").toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank()) {
                        onConfirm(
                            (existing ?: AccountEntity(
                                name = name.trim(),
                                kind = kind,
                                iconKey = chosen.first,
                                colorHex = chosen.second,
                                initialBalance = initBal
                            )).copy(
                                name = name.trim(),
                                kind = kind,
                                iconKey = chosen.first,
                                colorHex = chosen.second,
                                initialBalance = initBal
                            )
                        )
                    }
                }
            ) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
