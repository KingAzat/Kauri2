package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.service.CurrencyFormatter
import com.example.service.SafeCalculator
import com.example.ui.components.IconBadge
import com.example.ui.components.formatFriendlyDate
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KauriThemeExtras
import com.example.viewmodel.KauriUiState
import java.io.File
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    state: KauriUiState,
    initialType: String,
    existing: TransactionEntity?,
    onDismiss: () -> Unit,
    onAttachReceipt: (android.net.Uri, (String?) -> Unit) -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDuplicate: (TransactionEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    val context = LocalContext.current
    val extras = KauriThemeExtras.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember { mutableStateOf(existing?.type ?: initialType) }
    var expression by remember {
        mutableStateOf(existing?.let { CurrencyFormatter.formatPlain(it.amount, state.currency) } ?: "")
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var dateMs by remember { mutableLongStateOf(existing?.dateEpochMs ?: System.currentTimeMillis()) }
    var receiptPath by remember { mutableStateOf(existing?.receiptUri) }

    val activeAccounts = remember(state.accounts) { state.accounts.filter { !it.isArchived } }
    var accountId by remember { mutableStateOf(existing?.accountId ?: activeAccounts.firstOrNull()?.id) }
    var toAccountId by remember {
        mutableStateOf(existing?.toAccountId ?: activeAccounts.getOrNull(1)?.id ?: activeAccounts.firstOrNull()?.id)
    }

    val categoriesForType = remember(state.categories, type) {
        state.categories.filter { it.type == type }
    }
    var categoryId by remember {
        mutableStateOf(existing?.categoryId ?: categoriesForType.firstOrNull()?.id)
    }

    val evaluatedAmount = remember(expression) { SafeCalculator.evaluate(expression) }
    val showLiveResult = SafeCalculator.hasOperator(expression) && evaluatedAmount != null

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachReceipt(uri) { savedPath ->
                if (savedPath != null) receiptPath = savedPath
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Nouvelle opération" else "Modifier l'opération",
                    style = MaterialTheme.typography.headlineMedium
                )
                Row {
                    if (existing != null) {
                        IconButton(onClick = {
                            onDuplicate(existing)
                            onDismiss()
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Dupliquer")
                        }
                        IconButton(onClick = {
                            onDelete(existing.id)
                            onDismiss()
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                    }
                }
            }

            // Type Switcher
            val types = listOf(
                TransactionType.EXPENSE to "Dépense",
                TransactionType.INCOME to "Revenu",
                TransactionType.TRANSFER to "Virement"
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                types.forEachIndexed { idx, (code, label) ->
                    SegmentedButton(
                        selected = type == code,
                        onClick = {
                            type = code
                            categoryId = state.categories.firstOrNull { it.type == code }?.id
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, types.size),
                        modifier = Modifier.testTag("editor_type_$code")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            // Amount + Safe Calculator Field
            OutlinedTextField(
                value = expression,
                onValueChange = { expression = it },
                label = { Text("Montant ou calcul (${state.currency.symbol})") },
                placeholder = { Text("Ex: 2500+1500") },
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                trailingIcon = {
                    if (expression.isNotEmpty()) {
                        IconButton(onClick = { expression = expression.dropLast(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Effacer")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("editor_amount_input")
            )

            if (showLiveResult) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "= ${CurrencyFormatter.format(evaluatedAmount ?: 0.0, state.currency)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // Mini calculator operators row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("+", "-", "×", "÷", "C", "=").forEach { op ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (op == "=") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                when (op) {
                                    "C" -> expression = ""
                                    "=" -> evaluatedAmount?.let {
                                        expression = CurrencyFormatter.formatPlain(it, state.currency)
                                    }
                                    else -> expression += op
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = op,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                color = if (op == "=") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Currency-adapted Quick Increments
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.currency.quickIncrements) { inc ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val current = evaluatedAmount ?: 0.0
                            expression = CurrencyFormatter.formatPlain(current + inc, state.currency)
                        },
                        label = { Text("+${CurrencyFormatter.format(inc.toDouble(), state.currency, compact = true)}") }
                    )
                }
            }

            // Title Input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Libellé (optionnel)") },
                placeholder = { Text(if (type == TransactionType.TRANSFER) "Ex: Épargne mensuelle" else "Ex: Déjeuner, Taxi Yango…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("editor_title_input")
            )

            // Account Picker
            Text(if (type == TransactionType.TRANSFER) "Compte source" else "Compte / Portefeuille", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(activeAccounts, key = { it.id }) { acc ->
                    FilterChip(
                        selected = accountId == acc.id,
                        onClick = { accountId = acc.id },
                        label = { Text(acc.name) }
                    )
                }
            }

            if (type == TransactionType.TRANSFER) {
                Text("Compte destinataire", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeAccounts.filter { it.id != accountId }, key = { "to_${it.id}" }) { acc ->
                        FilterChip(
                            selected = toAccountId == acc.id,
                            onClick = { toAccountId = acc.id },
                            label = { Text(acc.name) }
                        )
                    }
                }
            } else {
                // Category Picker
                Text("Catégorie", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categoriesForType, key = { it.id }) { cat ->
                        val selected = categoryId == cat.id
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else extras.glassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { categoryId = cat.id }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconBadge(iconKey = cat.iconKey, colorHex = cat.colorHex, size = 28.dp, iconSize = 15.dp)
                                Text(cat.name, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Date Picker row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = formatFriendlyDate(dateMs) == "Aujourd'hui",
                    onClick = { dateMs = System.currentTimeMillis() },
                    label = { Text("Aujourd'hui") }
                )
                FilterChip(
                    selected = formatFriendlyDate(dateMs) == "Hier",
                    onClick = {
                        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                        dateMs = cal.timeInMillis
                    },
                    label = { Text("Hier") }
                )
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = dateMs }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                cal.set(Calendar.YEAR, y)
                                cal.set(Calendar.MONTH, m)
                                cal.set(Calendar.DAY_OF_MONTH, d)
                                dateMs = cal.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(formatFriendlyDate(dateMs))
                }
            }

            // Receipt Photo Picker (Zero-permission Android Photo Picker)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("attach_receipt_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (receiptPath == null) "Joindre un reçu" else "Changer la photo")
                }
                if (receiptPath != null) {
                    Box {
                        AsyncImage(
                            model = File(receiptPath!!),
                            contentDescription = "Photo du reçu",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(22.dp)
                                .clickable { receiptPath = null }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Retirer reçu", tint = MaterialTheme.colorScheme.onError, modifier = Modifier.padding(3.dp))
                        }
                    }
                }
            }

            // Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optionnel)") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Save Button
            Button(
                onClick = {
                    val amount = evaluatedAmount ?: 0.0
                    val accId = accountId ?: return@Button
                    if (amount <= 0.0) return@Button
                    val fallbackTitle = when (type) {
                        TransactionType.TRANSFER -> "Virement"
                        else -> categoriesForType.firstOrNull { it.id == categoryId }?.name ?: "Opération"
                    }
                    onSave(
                        (existing ?: TransactionEntity(
                            title = title.trim().ifBlank { fallbackTitle },
                            type = type,
                            amount = amount,
                            categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
                            accountId = accId,
                            toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                            dateEpochMs = dateMs,
                            note = note.trim(),
                            receiptUri = receiptPath
                        )).copy(
                            title = title.trim().ifBlank { fallbackTitle },
                            type = type,
                            amount = amount,
                            categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
                            accountId = accId,
                            toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                            dateEpochMs = dateMs,
                            note = note.trim(),
                            receiptUri = receiptPath
                        )
                    )
                    onDismiss()
                },
                enabled = (evaluatedAmount ?: 0.0) > 0.0 && accountId != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_transaction_button"),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(
                    text = if (existing == null) "Enregistrer l'opération" else "Mettre à jour",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
