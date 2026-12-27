package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.service.KauriCurrency
import com.example.ui.theme.KauriThemeExtras
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatFriendlyDate(epochMs: Long): String {
    val target = Calendar.getInstance().apply { timeInMillis = epochMs }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        target.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            target.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) -> "Aujourd'hui"
        target.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
            target.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR) -> "Hier"
        else -> SimpleDateFormat("EEEE d MMM", Locale.FRANCE)
            .format(Date(epochMs))
            .replaceFirstChar { it.titlecase(Locale.FRANCE) }
    }
}

fun formatShortTime(epochMs: Long): String =
    SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(epochMs))

@Composable
fun TransactionItemCard(
    tx: TransactionEntity,
    category: CategoryEntity?,
    account: AccountEntity?,
    toAccount: AccountEntity?,
    currency: KauriCurrency,
    discreet: Boolean,
    onClick: () -> Unit,
    onDuplicate: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extras = KauriThemeExtras.colors
    var menuExpanded by remember { mutableStateOf(false) }

    val amountColor = when (tx.type) {
        TransactionType.INCOME -> extras.income
        TransactionType.TRANSFER -> extras.transfer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val signedAmount = when (tx.type) {
        TransactionType.INCOME -> tx.amount
        TransactionType.EXPENSE -> -tx.amount
        else -> tx.amount
    }
    val iconKey = when (tx.type) {
        TransactionType.TRANSFER -> "wallet"
        else -> category?.iconKey ?: "category"
    }
    val badgeColor = when (tx.type) {
        TransactionType.TRANSFER -> 0xFF1E6CE0
        else -> category?.colorHex ?: 0xFF5B7596
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (tx.type == TransactionType.TRANSFER) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = extras.transfer.copy(alpha = 0.14f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = extras.transfer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else {
                IconBadge(iconKey = iconKey, colorHex = badgeColor, size = 44.dp, iconSize = 22.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (tx.source == "VOICE_AI") {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Ajouté par IA",
                            tint = extras.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (tx.source == "RECURRING") {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = "Récurrent",
                            tint = extras.mutedText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (!tx.receiptUri.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "Reçu joint",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                val accountLine = if (tx.type == TransactionType.TRANSFER) {
                    "${account?.name ?: "Compte"} → ${toAccount?.name ?: "Compte"}"
                } else {
                    listOfNotNull(category?.name, account?.name).joinToString(" • ")
                }
                Text(
                    text = accountLine.ifBlank { formatShortTime(tx.dateEpochMs) },
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                AmountText(
                    amount = signedAmount,
                    currency = currency,
                    discreet = discreet,
                    showSign = tx.type != TransactionType.TRANSFER,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = amountColor
                )
                Text(
                    text = formatShortTime(tx.dateEpochMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.mutedText
                )
            }
            if (onDuplicate != null || onDelete != null) {
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("tx_menu_${tx.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Options de l'opération",
                            tint = extras.mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        if (onDuplicate != null) {
                            DropdownMenuItem(
                                text = { Text("Dupliquer") },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicate()
                                }
                            )
                        }
                        if (onDelete != null) {
                            DropdownMenuItem(
                                text = { Text("Supprimer", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.width(10.dp))
            }
        }
    }
}
