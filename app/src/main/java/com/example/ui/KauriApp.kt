package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.service.BiometricHelper
import com.example.ui.components.AmbientBackdrop
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TransactionEditorSheet
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.VoiceEntrySheet
import com.example.ui.theme.Blue500
import com.example.ui.theme.Blue700
import com.example.ui.theme.Blue900
import com.example.ui.theme.Blue950
import com.example.ui.theme.IceCyan
import com.example.ui.theme.KauriTheme
import com.example.ui.theme.KauriThemeExtras
import com.example.ui.theme.PrismLavender
import com.example.ui.theme.PrismRose
import com.example.viewmodel.KauriViewModel

object KauriRoutes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val STATS = "stats"
    const val BUDGETS = "budgets"
    const val ACCOUNTS = "accounts"
    const val SETTINGS = "settings"
}

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainDestinations = listOf(
    NavDestination(KauriRoutes.HOME, "Accueil", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(KauriRoutes.TRANSACTIONS, "Activité", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    NavDestination(KauriRoutes.STATS, "Stats", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    NavDestination(KauriRoutes.BUDGETS, "Budgets", Icons.Rounded.PieChart, Icons.Outlined.PieChart),
    NavDestination(KauriRoutes.ACCOUNTS, "Comptes", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
)

@Composable
fun KauriApp(viewModel: KauriViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val aiTestState by viewModel.aiTestState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val darkTheme = when (state.prefs.themeMode) {
        "DARK" -> true
        "SYSTEM" -> isSystemInDarkTheme()
        else -> false
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (context as? FragmentActivity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    var isUnlocked by remember { mutableStateOf(true) }
    var lockChecked by remember { mutableStateOf(false) }

    LaunchedEffect(state.isReady, state.prefs.biometricLockEnabled) {
        if (state.isReady && !lockChecked) {
            lockChecked = true
            if (state.prefs.biometricLockEnabled && BiometricHelper.canAuthenticate(context)) {
                isUnlocked = false
            }
        }
    }

    KauriTheme(darkTheme = darkTheme, reduceTransparency = state.prefs.reduceTransparency) {
        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(Unit) {
            viewModel.events.collect { msg ->
                snackbarHostState.showSnackbar(msg)
            }
        }

        if (!isUnlocked) {
            BiometricLockScreen(
                onUnlockClick = {
                    val activity = context as? FragmentActivity
                    if (activity != null) {
                        BiometricHelper.authenticate(
                            activity = activity,
                            onSuccess = { isUnlocked = true },
                            onError = {}
                        )
                    } else {
                        isUnlocked = true
                    }
                }
            )
            return@KauriTheme
        }

        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: KauriRoutes.HOME

        var showEditorSheet by remember { mutableStateOf(false) }
        var editorInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
        var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
        var showVoiceSheet by remember { mutableStateOf(false) }

        fun openNewTransaction(type: String = TransactionType.EXPENSE) {
            editingTransaction = null
            editorInitialType = type
            showEditorSheet = true
        }

        fun openEditTransaction(tx: TransactionEntity) {
            editingTransaction = tx
            editorInitialType = tx.type
            showEditorSheet = true
        }

        fun navigateTopLevel(route: String) {
            navController.navigate(route) {
                popUpTo(KauriRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        AmbientBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        if (currentRoute != KauriRoutes.SETTINGS) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(bottom = if (isWideScreen) 8.dp else 72.dp)
                            ) {
                                FloatingActionButton(
                                    onClick = { showVoiceSheet = true },
                                    containerColor = KauriThemeExtras.colors.glassSurfaceStrong,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .border(BorderStroke(1.dp, KauriThemeExtras.colors.glassBorder), CircleShape)
                                        .testTag("fab_voice")
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = "Saisie vocale IA")
                                }
                                FloatingActionButton(
                                    onClick = { openNewTransaction(TransactionType.EXPENSE) },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White,
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("fab_add_tx")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Nouvelle opération")
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    val contentBottomPad = PaddingValues(
                        bottom = if (isWideScreen || currentRoute == KauriRoutes.SETTINGS) 16.dp else 88.dp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(top = 0.dp)
                    ) {
                        if (isWideScreen) {
                            NavigationRail(
                                containerColor = KauriThemeExtras.colors.glassSurface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = "K",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(16.dp))
                                mainDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = KauriRoutes.HOME,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(KauriRoutes.HOME) {
                                    HomeScreen(
                                        state = state,
                                        contentBottomPadding = contentBottomPad,
                                        onToggleDiscreet = { viewModel.setDiscreetMode(!state.prefs.discreetMode) },
                                        onOpenSettings = { navController.navigate(KauriRoutes.SETTINGS) },
                                        onOpenVoice = { showVoiceSheet = true },
                                        onQuickAdd = { openNewTransaction(it) },
                                        onEditTransaction = { openEditTransaction(it) },
                                        onDuplicateTransaction = { viewModel.duplicateTransaction(it) },
                                        onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                        onNavigateTransactions = { navigateTopLevel(KauriRoutes.TRANSACTIONS) },
                                        onNavigateBudgets = { navigateTopLevel(KauriRoutes.BUDGETS) },
                                        onNavigateStats = { navigateTopLevel(KauriRoutes.STATS) },
                                        onNavigateAccounts = { navigateTopLevel(KauriRoutes.ACCOUNTS) }
                                    )
                                }
                                composable(KauriRoutes.TRANSACTIONS) {
                                    TransactionsScreen(
                                        state = state,
                                        contentBottomPadding = contentBottomPad,
                                        onShiftMonth = { viewModel.shiftMonth(it) },
                                        onEditTransaction = { openEditTransaction(it) },
                                        onDuplicateTransaction = { viewModel.duplicateTransaction(it) },
                                        onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                        onExportCsv = { viewModel.exportCsv() }
                                    )
                                }
                                composable(KauriRoutes.STATS) {
                                    StatsScreen(
                                        state = state,
                                        contentBottomPadding = contentBottomPad,
                                        onShiftMonth = { viewModel.shiftMonth(it) }
                                    )
                                }
                                composable(KauriRoutes.BUDGETS) {
                                    BudgetsScreen(
                                        state = state,
                                        contentBottomPadding = contentBottomPad,
                                        onShiftMonth = { viewModel.shiftMonth(it) },
                                        onSaveBudget = { catId, limit -> viewModel.saveBudget(catId, limit) },
                                        onDeleteBudget = { viewModel.deleteBudget(it) },
                                        onCarryOverBudgets = { viewModel.carryOverPreviousBudgets() },
                                        onSaveGoal = { viewModel.saveGoal(it) },
                                        onAdjustGoal = { g, d -> viewModel.adjustGoal(g, d) },
                                        onDeleteGoal = { viewModel.deleteGoal(it) },
                                        onSaveRecurring = { viewModel.saveRecurring(it) },
                                        onToggleRecurring = { viewModel.toggleRecurring(it) },
                                        onExecuteRecurringNow = { viewModel.executeRecurringNow(it) },
                                        onDeleteRecurring = { viewModel.deleteRecurring(it) }
                                    )
                                }
                                composable(KauriRoutes.ACCOUNTS) {
                                    AccountsScreen(
                                        state = state,
                                        contentBottomPadding = contentBottomPad,
                                        onSaveAccount = { viewModel.saveAccount(it) },
                                        onToggleArchive = { viewModel.toggleArchiveAccount(it) },
                                        onOpenTransfer = { openNewTransaction(TransactionType.TRANSFER) },
                                        onOpenSettings = { navController.navigate(KauriRoutes.SETTINGS) }
                                    )
                                }
                                composable(KauriRoutes.SETTINGS) {
                                    SettingsScreen(
                                        state = state,
                                        aiTestState = aiTestState,
                                        contentBottomPadding = PaddingValues(bottom = 24.dp),
                                        onBack = { navController.popBackStack() },
                                        onSetCurrency = { viewModel.setCurrency(it) },
                                        onSetThemeMode = { viewModel.setThemeMode(it) },
                                        onSetReduceTransparency = { viewModel.setReduceTransparency(it) },
                                        onSetDiscreetMode = { viewModel.setDiscreetMode(it) },
                                        onSetBiometricLock = { viewModel.setBiometricLock(it) },
                                        onSetBudgetAlerts = { viewModel.setBudgetAlerts(it) },
                                        onSetDailyReminder = { en, h, m -> viewModel.setDailyReminder(en, h, m) },
                                        onSendTestNotification = { viewModel.sendTestNotification() },
                                        onSetPreferAiVoice = { viewModel.setPreferAiVoice(it) },
                                        onTestAiConnection = { viewModel.testAiConnection() },
                                        onExportCsv = { viewModel.exportCsv() },
                                        onExportJsonBackup = { viewModel.exportJsonBackup() },
                                        onImportJsonBackup = { viewModel.importJsonBackup(it) },
                                        onResetToEmptyDefaults = { viewModel.resetToEmptyDefaults() },
                                        onClearAllData = { viewModel.clearAllData() },
                                        onNotifyMessage = { viewModel.reportMessage(it) }
                                    )
                                }
                            }
                        }
                    }

                    // Keep reference to innerPadding to satisfy unused check
                    @Suppress("UNUSED_EXPRESSION")
                    innerPadding
                }

                // Floating Liquid Glass Bottom Navigation Bar (Compact screens only)
                if (!isWideScreen && currentRoute != KauriRoutes.SETTINGS) {
                    FloatingGlassBottomBar(
                        currentRoute = currentRoute,
                        onSelectRoute = { navigateTopLevel(it) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (showEditorSheet) {
            TransactionEditorSheet(
                state = state,
                initialType = editorInitialType,
                existing = editingTransaction,
                onDismiss = { showEditorSheet = false },
                onAttachReceipt = { uri, cb -> viewModel.attachReceipt(uri, cb) },
                onSave = { tx -> viewModel.saveTransaction(tx) },
                onDuplicate = { tx -> viewModel.duplicateTransaction(tx) },
                onDelete = { id -> viewModel.deleteTransaction(id) }
            )
        }

        if (showVoiceSheet) {
            VoiceEntrySheet(
                state = state,
                voiceState = voiceState,
                onDismiss = { showVoiceSheet = false },
                onAnalyzeText = { text, forceLocal -> viewModel.parseVoiceText(text, forceLocal) },
                onAnalyzeAudio = { file -> viewModel.parseVoiceAudio(file) },
                onToggleDraft = { idx -> viewModel.toggleVoiceDraft(idx) },
                onCommitDrafts = { viewModel.commitVoiceDrafts { showVoiceSheet = false } },
                onReset = { viewModel.resetVoiceState() }
            )
        }
    }
}

@Composable
private fun FloatingGlassBottomBar(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = KauriThemeExtras.colors
    val rimBrush = Brush.linearGradient(
        colors = if (extras.isDark) {
            listOf(Color.White.copy(alpha = 0.36f), PrismLavender.copy(alpha = 0.20f), IceCyan.copy(alpha = 0.20f))
        } else {
            listOf(Color.White, PrismLavender.copy(alpha = 0.58f), PrismRose.copy(alpha = 0.30f), IceCyan.copy(alpha = 0.55f), Color.White)
        }
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (extras.isDark) 10.dp else 18.dp,
                shape = CircleShape,
                ambientColor = extras.glassShadow,
                spotColor = extras.glassShadow
            ),
        shape = CircleShape,
        color = extras.glassSurfaceStrong,
        border = BorderStroke(1.2.dp, rimBrush)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            mainDestinations.forEach { dest ->
                val selected = currentRoute == dest.route
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(
                            if (selected) {
                                if (extras.isDark) Blue500.copy(alpha = 0.28f) else Blue500.copy(alpha = 0.13f)
                            } else Color.Transparent
                        )
                        .clickable { onSelectRoute(dest.route) }
                        .padding(vertical = 8.dp)
                        .testTag("nav_${dest.route}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else extras.mutedText,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) MaterialTheme.colorScheme.primary else extras.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BiometricLockScreen(onUnlockClick: () -> Unit) {
    val bgBrush = Brush.verticalGradient(listOf(Blue700, Blue900, Blue950))
    Box(
        modifier = Modifier.fillMaxSize().background(bgBrush),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = Color.White, modifier = Modifier.size(46.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text("Kauri verrouillé", style = MaterialTheme.typography.headlineLarge, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Confirmez votre identité pour accéder à vos données locales.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f)
            )
            Spacer(Modifier.height(28.dp))
            Button(onClick = onUnlockClick, modifier = Modifier.testTag("unlock_biometric_button")) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Déverrouiller")
            }
        }
    }
}
