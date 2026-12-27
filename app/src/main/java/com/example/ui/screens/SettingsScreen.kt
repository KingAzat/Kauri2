package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.service.BiometricHelper
import com.example.service.KauriCurrency
import com.example.service.NotificationHelper
import com.example.ui.components.GlassCard
import com.example.ui.theme.KauriThemeExtras
import com.example.viewmodel.AiTestUiState
import com.example.viewmodel.KauriUiState

@Composable
fun SettingsScreen(
    state: KauriUiState,
    aiTestState: AiTestUiState,
    contentBottomPadding: PaddingValues,
    onBack: () -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetReduceTransparency: (Boolean) -> Unit,
    onSetDiscreetMode: (Boolean) -> Unit,
    onSetBiometricLock: (Boolean) -> Unit,
    onSetBudgetAlerts: (Boolean) -> Unit,
    onSetDailyReminder: (Boolean, Int?, Int?) -> Unit,
    onSendTestNotification: () -> Unit,
    onSetPreferAiVoice: (Boolean) -> Unit,
    onTestAiConnection: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: (android.net.Uri) -> Unit,
    onResetToEmptyDefaults: () -> Unit,
    onClearAllData: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val extras = KauriThemeExtras.colors
    val biometricAvailable = remember { BiometricHelper.canAuthenticate(context) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    var pendingReminderTime by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val t = pendingReminderTime
            pendingReminderTime = null
            onSetDailyReminder(true, t?.first, t?.second)
        } else {
            pendingReminderTime = null
            onNotifyMessage("Permission de notification refusée. Activez-la dans les réglages Android.")
        }
    }

    val testNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSendTestNotification()
        } else {
            onNotifyMessage("Permission de notification refusée. Activez-la dans les réglages Android.")
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportJsonBackup(uri)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = contentBottomPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Réglages",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Currency
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Devise principale", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${state.currency.label} (${state.currency.code})",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.mutedText
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(KauriCurrency.entries) { cur ->
                        FilterChip(
                            selected = state.currency == cur,
                            onClick = { onSetCurrency(cur.code) },
                            label = { Text("${cur.code} • ${cur.symbol}") },
                            modifier = Modifier.testTag("currency_chip_${cur.code}")
                        )
                    }
                }
            }
        }

        // Voix & IA (Gemini via Firebase AI Logic)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = extras.accent)
                    Spacer(Modifier.width(8.dp))
                    Text("Voix & IA (Gemini)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Sécurisé par Firebase AI Logic — aucune clé API requise. Bascule automatiquement sur le parseur local français hors-ligne.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.mutedText
                )
                Spacer(Modifier.height(10.dp))
                SettingsToggleRow(
                    title = "Activer l'analyse Gemini prioritaire",
                    subtitle = "Sinon, utilise uniquement le parseur local FR",
                    checked = state.prefs.preferAiVoice,
                    onCheckedChange = onSetPreferAiVoice
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onTestAiConnection,
                        enabled = aiTestState !is AiTestUiState.Testing,
                        modifier = Modifier.testTag("test_gemini_button")
                    ) {
                        if (aiTestState is AiTestUiState.Testing) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.width(18.dp).height(18.dp))
                        } else {
                            Text("Tester Gemini")
                        }
                    }
                    when (aiTestState) {
                        is AiTestUiState.Success -> Text(aiTestState.message, style = MaterialTheme.typography.labelSmall, color = extras.income, modifier = Modifier.weight(1f))
                        is AiTestUiState.Error -> Text(aiTestState.message, style = MaterialTheme.typography.labelSmall, color = extras.danger, modifier = Modifier.weight(1f))
                        else -> Unit
                    }
                }
            }
        }

        // Notifications
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Notifications locales", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                SettingsToggleRow(
                    title = "Alertes de budget (80 % / 100 %)",
                    subtitle = "Notification instantanée lors d'un dépassement",
                    checked = state.prefs.budgetAlertsEnabled,
                    onCheckedChange = onSetBudgetAlerts
                )
                Spacer(Modifier.height(8.dp))
                SettingsToggleRow(
                    title = "Rappel quotidien",
                    subtitle = "Heure : ${String.format("%02d:%02d", state.prefs.dailyReminderHour, state.prefs.dailyReminderMinute)}",
                    checked = state.prefs.dailyReminderEnabled,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onSetDailyReminder(enable, null, null)
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                                        pendingReminderTime = h to m
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSetDailyReminder(true, h, m)
                                    }
                                },
                                state.prefs.dailyReminderHour,
                                state.prefs.dailyReminderMinute,
                                true
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Heure")
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                                testNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestNotification()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("send_test_notif_button")
                    ) {
                        Text("Tester")
                    }
                }
            }
        }

        // Security & Privacy
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Sécurité & confidentialité", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                SettingsToggleRow(
                    title = "Mode discret",
                    subtitle = "Masque les soldes et montants à l'écran",
                    checked = state.prefs.discreetMode,
                    onCheckedChange = onSetDiscreetMode,
                    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = extras.mutedText) }
                )
                Spacer(Modifier.height(8.dp))
                SettingsToggleRow(
                    title = "Verrouillage biométrique",
                    subtitle = if (biometricAvailable) "Empreinte / Visage ou code appareil" else "Indisponible sur cet appareil",
                    checked = state.prefs.biometricLockEnabled && biometricAvailable,
                    enabled = biometricAvailable,
                    onCheckedChange = onSetBiometricLock
                )
            }
        }

        // Appearance
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Apparence Liquid Glass", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SYSTEM" to "Système", "LIGHT" to "Clair", "DARK" to "Sombre").forEach { (code, label) ->
                        FilterChip(
                            selected = state.prefs.themeMode == code,
                            onClick = { onSetThemeMode(code) },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                SettingsToggleRow(
                    title = "Réduire la transparence",
                    subtitle = "Cartes opaques pour un contraste maximal",
                    checked = state.prefs.reduceTransparency,
                    onCheckedChange = onSetReduceTransparency
                )
            }
        }

        // Export & Backup
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Export & sauvegarde locale", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "100 % local-first : aucun compte ni serveur requis. Vos données restent sur votre appareil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.mutedText
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExportCsv, modifier = Modifier.fillMaxWidth().testTag("settings_export_csv")) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Exporter en CSV (Excel FR)")
                    }
                    OutlinedButton(onClick = onExportJsonBackup, modifier = Modifier.fillMaxWidth().testTag("settings_export_json")) {
                        Icon(Icons.Rounded.Backup, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sauvegarde complète JSON")
                    }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.fillMaxWidth().testTag("settings_import_json")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Restaurer une sauvegarde JSON")
                    }
                }
            }
        }

        // Data management
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Données locales", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Remettre à 0")
                    }
                    OutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.weight(1f)) {
                        Text("Tout effacer", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Réinitialiser à 0 ?") },
            text = { Text("Toutes vos opérations, budgets, objectifs et soldes seront remis à 0. Les portefeuilles et catégories par défaut seront conservés.") },
            confirmButton = {
                Button(onClick = {
                    confirmReset = false
                    onResetToEmptyDefaults()
                }) { Text("Réinitialiser") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Annuler") } }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Tout effacer ?") },
            text = { Text("Toutes vos opérations, budgets, objectifs et comptes locaux seront définitivement supprimés.") },
            confirmButton = {
                Button(onClick = {
                    confirmClear = false
                    onClearAllData()
                }) { Text("Supprimer") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else KauriThemeExtras.colors.mutedText
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KauriThemeExtras.colors.mutedText
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
