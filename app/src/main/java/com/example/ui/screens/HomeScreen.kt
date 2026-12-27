package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.service.CurrencyFormatter
import com.example.service.FinancialHealthService
import com.example.ui.components.AmountText
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.GlassCard
import com.example.ui.components.HealthScoreRing
import com.example.ui.components.IconBadge
import com.example.ui.components.ScalePressable
import com.example.ui.components.SectionHeader
import com.example.ui.components.TransactionItemCard
import com.example.ui.theme.Blue500
import com.example.ui.theme.Blue600
import com.example.ui.theme.Blue700
import com.example.ui.theme.Blue800
import com.example.ui.theme.IceCyan
import com.example.ui.theme.KauriThemeExtras
import com.example.ui.theme.PearlCream
import com.example.ui.theme.PrismLavender
import com.example.ui.theme.PrismRose
import com.example.ui.theme.Sky400
import com.example.viewmodel.KauriUiState
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: KauriUiState,
    contentBottomPadding: PaddingValues,
    onToggleDiscreet: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVoice: () -> Unit,
    onQuickAdd: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDuplicateTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onNavigateTransactions: () -> Unit,
    onNavigateBudgets: () -> Unit,
    onNavigateStats: () -> Unit,
    onNavigateAccounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = KauriThemeExtras.colors
    val catMap = state.categories.associateBy { it.id }
    val accMap = state.accounts.associateBy { it.id }
    val activeBalances = state.accountBalances.filter { !it.account.isArchived }
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Bonjour"
        in 12..17 -> "Bon après-midi"
        else -> "Bonsoir"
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
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "$greeting • Kauri",
                        style = MaterialTheme.typography.labelLarge,
                        color = extras.accent
                    )
                    Text(
                        text = FinancialHealthService.formatYearMonthLabel(state.selectedYearMonth),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleDiscreet,
                        modifier = Modifier.testTag("toggle_discreet_button")
                    ) {
                        Icon(
                            imageVector = if (state.prefs.discreetMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (state.prefs.discreetMode) "Afficher les soldes" else "Masquer les soldes",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Réglages",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Hero Net Balance Card — Refractive iOS 26 Liquid Glass Widget
        item {
            val rimBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color.White.copy(alpha = 0.65f),
                    PrismLavender.copy(alpha = 0.72f),
                    PrismRose.copy(alpha = 0.48f),
                    IceCyan.copy(alpha = 0.80f),
                    Color.White.copy(alpha = 0.90f)
                )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .border(BorderStroke(1.6.dp, rimBrush), RoundedCornerShape(32.dp))
            ) {
                // Internal flowing silk refraction matching the attached reference card
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    // Base luminous sky-to-pearl glass wash
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFB7C9DB).copy(alpha = 0.78f),
                                Color(0xFF7CB7F2).copy(alpha = 0.88f),
                                Blue600.copy(alpha = 0.94f),
                                Blue800.copy(alpha = 0.92f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        )
                    )
                    // Soft warm pearl-ivory corner glow (top-left of reference card)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(PearlCream.copy(alpha = 0.72f), Color.Transparent),
                            center = Offset(w * 0.08f, h * 0.28f),
                            radius = w * 0.56f
                        )
                    )
                    // Sweeping liquid blue silk ribbon inside the card
                    val innerRibbon = Path().apply {
                        moveTo(-w * 0.05f, h * 0.78f)
                        cubicTo(w * 0.30f, h * 0.32f, w * 0.64f, h * 0.56f, w * 1.08f, h * 0.14f)
                        lineTo(w * 1.08f, h * 1.05f)
                        lineTo(-w * 0.05f, h * 1.05f)
                        close()
                    }
                    drawPath(
                        path = innerRibbon,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF4CA5FA).copy(alpha = 0.82f),
                                Blue700.copy(alpha = 0.90f),
                                Blue800.copy(alpha = 0.85f)
                            ),
                            start = Offset(0f, h * 0.35f),
                            end = Offset(w, h)
                        )
                    )
                    // Top specular reflection glaze
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.30f), Color.Transparent),
                            startY = 0f,
                            endY = h * 0.42f
                        )
                    )
                    // Right-edge cyan refraction bloom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(IceCyan.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(w * 0.94f, h * 0.48f),
                            radius = w * 0.38f
                        )
                    )
                }
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Solde total net",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.50f))
                        ) {
                            Text(
                                text = state.currency.code,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    AmountText(
                        amount = state.totalNetBalance,
                        currency = state.currency,
                        discreet = state.prefs.discreetMode,
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroFlowPill(
                            label = "Revenus",
                            amount = state.monthIncome,
                            currency = state.currency,
                            discreet = state.prefs.discreetMode,
                            icon = Icons.Rounded.ArrowDownward,
                            tint = Color(0xFF9DF5E3),
                            modifier = Modifier.weight(1f)
                        )
                        HeroFlowPill(
                            label = "Dépenses",
                            amount = state.monthExpense,
                            currency = state.currency,
                            discreet = state.prefs.discreetMode,
                            icon = Icons.Rounded.ArrowUpward,
                            tint = Color(0xFFFFCFD9),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Projection fin de mois",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                            AmountText(
                                amount = state.healthScore.projectedEndOfMonthNet,
                                currency = state.currency,
                                discreet = state.prefs.discreetMode,
                                showSign = true,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (state.healthScore.projectedEndOfMonthNet >= 0) IceCyan else Color(0xFFFFCFD9)
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    label = "Dépense",
                    icon = Icons.Rounded.ArrowUpward,
                    tint = extras.expense,
                    onClick = { onQuickAdd(TransactionType.EXPENSE) },
                    modifier = Modifier.weight(1f).testTag("quick_add_expense")
                )
                QuickActionTile(
                    label = "Revenu",
                    icon = Icons.Rounded.ArrowDownward,
                    tint = extras.income,
                    onClick = { onQuickAdd(TransactionType.INCOME) },
                    modifier = Modifier.weight(1f).testTag("quick_add_income")
                )
                QuickActionTile(
                    label = "Virement",
                    icon = Icons.Rounded.SwapHoriz,
                    tint = extras.transfer,
                    onClick = { onQuickAdd(TransactionType.TRANSFER) },
                    modifier = Modifier.weight(1f).testTag("quick_add_transfer")
                )
                QuickActionTile(
                    label = "Voix IA",
                    icon = Icons.Rounded.Mic,
                    tint = extras.accent,
                    highlight = true,
                    onClick = onOpenVoice,
                    modifier = Modifier.weight(1f).testTag("quick_voice_button")
                )
            }
        }

        // Financial Health Score Compact Card
        item {
            GlassCard(
                onClick = onNavigateStats,
                modifier = Modifier.fillMaxWidth().testTag("health_score_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    HealthScoreRing(score = state.healthScore.score, size = 76.dp, strokeWidth = 7.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = extras.accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Santé financière : ${state.healthScore.gradeLabel}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = state.healthScore.advice,
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Wallets / Accounts Horizontal Strip
        if (activeBalances.isNotEmpty()) {
            item {
                SectionHeader(title = "Comptes", actionLabel = "Gérer", onAction = onNavigateAccounts)
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(activeBalances, key = { it.account.id }) { ab ->
                        GlassCard(
                            modifier = Modifier.width(162.dp),
                            shape = RoundedCornerShape(22.dp),
                            contentPadding = PaddingValues(14.dp),
                            onClick = onNavigateAccounts
                        ) {
                            IconBadge(iconKey = ab.account.iconKey, colorHex = ab.account.colorHex, size = 38.dp, iconSize = 20.dp)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = ab.account.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = extras.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            AmountText(
                                amount = ab.balance,
                                currency = state.currency,
                                discreet = state.prefs.discreetMode,
                                compact = true,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        // Top Budgets Preview
        if (state.budgetProgress.isNotEmpty()) {
            item {
                SectionHeader(title = "Budgets actifs", actionLabel = "Voir tout", onAction = onNavigateBudgets)
                Spacer(Modifier.height(10.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        state.budgetProgress.take(3).forEach { bp ->
                            val barColor = when {
                                bp.ratio >= 1.0f -> extras.danger
                                bp.ratio >= 0.8f -> extras.warning
                                else -> extras.income
                            }
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = bp.category?.name ?: "Catégorie",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${(bp.ratio * 100f).roundToInt()} % • ${CurrencyFormatter.format(bp.spent, state.currency, discreet = state.prefs.discreetMode, compact = true)} / ${CurrencyFormatter.format(bp.budget.limitAmount, state.currency, discreet = state.prefs.discreetMode, compact = true)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = barColor
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { bp.ratio.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionHeader(title = "Activité récente", actionLabel = "Historique", onAction = onNavigateTransactions)
        }
        if (state.transactions.isEmpty()) {
            item {
                EmptyStateBlock(
                    iconKey = "receipt_long",
                    title = "Aucune opération pour l'instant",
                    subtitle = "Appuyez sur + ou sur le micro pour enregistrer votre première dépense."
                )
            }
        } else {
            items(state.transactions.take(6), key = { it.id }) { tx ->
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
}

@Composable
private fun HeroFlowPill(
    label: String,
    amount: Double,
    currency: com.example.service.KauriCurrency,
    discreet: Boolean,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.11f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
                AmountText(
                    amount = amount,
                    currency = currency,
                    discreet = discreet,
                    compact = true,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val extras = KauriThemeExtras.colors
    ScalePressable(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (highlight) extras.accentContainer else extras.glassSurface)
            .border(
                BorderStroke(1.dp, if (highlight) extras.accent.copy(alpha = 0.42f) else extras.glassBorder),
                RoundedCornerShape(22.dp)
            )
            .padding(vertical = 12.dp, horizontal = 4.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
