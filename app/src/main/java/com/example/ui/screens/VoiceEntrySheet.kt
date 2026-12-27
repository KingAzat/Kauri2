package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.TransactionType
import com.example.service.AudioRecorderHelper
import com.example.ui.components.AmountText
import com.example.ui.components.GlassCard
import com.example.ui.components.formatFriendlyDate
import com.example.ui.theme.Blue500
import com.example.ui.theme.Blue700
import com.example.ui.theme.IceCyan
import com.example.ui.theme.KauriThemeExtras
import com.example.ui.theme.Sky400
import com.example.viewmodel.KauriUiState
import com.example.viewmodel.VoiceUiState
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceEntrySheet(
    state: KauriUiState,
    voiceState: VoiceUiState,
    onDismiss: () -> Unit,
    onAnalyzeText: (String, Boolean) -> Unit,
    onAnalyzeAudio: (File) -> Unit,
    onToggleDraft: (Int) -> Unit,
    onCommitDrafts: () -> Unit,
    onReset: () -> Unit
) {
    val context = LocalContext.current
    val extras = KauriThemeExtras.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val recorder = remember { AudioRecorderHelper(context) }

    var inputText by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableStateOf(0) }
    var amplitude by remember { mutableFloatStateOf(0.15f) }
    var recorderMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { recorder.releaseSafely() }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            var ticks = 0
            while (isRecording) {
                val raw = recorder.getMaxAmplitude()
                amplitude = (raw / 22_000f).coerceIn(0.15f, 1.0f)
                delay(100)
                ticks++
                if (ticks % 10 == 0) recordingSeconds++
            }
        }
        amplitude = 0.15f
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            recorderMessage = null
            if (recorder.startRecording() != null) {
                isRecording = true
            } else {
                recorderMessage = "Impossible d'accéder au micro sur cet appareil. Utilisez la saisie texte ci-dessous."
            }
        } else {
            recorderMessage = "Permission micro refusée. Utilisez la saisie texte ci-dessous."
        }
    }

    val examples = listOf(
        "Taxi 2500 Wave, repas 3500 espèces",
        "Quinze mille courses hier Orange Money",
        "Reçu salaire 250000 banque",
        "Virement 50k banque vers épargne"
    )

    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse_scale"
    )

    ModalBottomSheet(
        onDismissRequest = {
            if (isRecording) {
                recorder.stopRecording()?.delete()
                isRecording = false
            }
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Saisie vocale hybride", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = if (state.prefs.preferAiVoice) "Gemini IA + parseur local FR hors-ligne" else "Mode parseur local FR hors-ligne",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.mutedText
                    )
                }
                IconButton(onClick = {
                    if (isRecording) {
                        recorder.stopRecording()?.delete()
                        isRecording = false
                    }
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                }
            }

            // Animated Mic Orb
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                if (isRecording) {
                    Box(
                        modifier = Modifier
                            .size((110 + amplitude * 36).dp)
                            .graphicsLayer {
                                scaleX = pulseScale
                                scaleY = pulseScale
                            }
                            .clip(CircleShape)
                            .background(extras.accent.copy(alpha = 0.24f))
                    )
                }
                val orbBrush = if (isRecording) {
                    Brush.linearGradient(listOf(extras.danger, Sky400))
                } else {
                    Brush.linearGradient(listOf(Blue500, Blue700))
                }
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(orbBrush)
                        .clickable(enabled = voiceState !is VoiceUiState.Analyzing) {
                            if (isRecording) {
                                isRecording = false
                                val file = recorder.stopRecording()
                                if (file != null) {
                                    recorderMessage = null
                                    onAnalyzeAudio(file)
                                } else {
                                    recorderMessage = "Enregistrement trop court ou vide. Maintenez la dictée au moins 1 seconde."
                                }
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    if (recorder.startRecording() != null) {
                                        recorderMessage = null
                                        isRecording = true
                                    } else {
                                        recorderMessage = "Impossible d'accéder au micro sur cet appareil. Utilisez la saisie texte ci-dessous."
                                    }
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                        .testTag("voice_record_orb"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isRecording) "Arrêter la dictée" else "Démarrer la dictée vocale",
                        tint = if (isRecording) Color.White else IceCyan,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            Text(
                text = when {
                    isRecording -> String.format("Écoute en cours (%02d:%02d)… appuyez pour analyser", recordingSeconds / 60, recordingSeconds % 60)
                    voiceState is VoiceUiState.Analyzing -> "Analyse en cours…"
                    else -> "Appuyez pour dicter ou écrivez ci-dessous"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (isRecording) extras.danger else extras.mutedText
            )

            if (recorderMessage != null) {
                Text(recorderMessage!!, style = MaterialTheme.typography.bodySmall, color = extras.warning)
            }

            // Text Input Alternative
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("Ou dictez / tapez en français") },
                placeholder = { Text("Ex: Taxi 2000 Wave, repas 3500 espèces") },
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("voice_text_input")
            )

            // Example Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                items(examples) { ex ->
                    FilterChip(
                        selected = false,
                        onClick = { inputText = ex },
                        label = { Text(ex, maxLines = 1) }
                    )
                }
            }

            // Action Buttons (IA + Local Offline)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onAnalyzeText(inputText, true) },
                    enabled = inputText.isNotBlank() && voiceState !is VoiceUiState.Analyzing,
                    modifier = Modifier.weight(1f).testTag("voice_parse_local_button")
                ) {
                    Icon(Icons.Rounded.OfflineBolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Local FR")
                }
                Button(
                    onClick = { onAnalyzeText(inputText, false) },
                    enabled = inputText.isNotBlank() && state.prefs.preferAiVoice && voiceState !is VoiceUiState.Analyzing,
                    modifier = Modifier.weight(1f).testTag("voice_parse_ai_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (state.prefs.preferAiVoice) "Analyser IA" else "IA off")
                }
            }

            // Results Section
            when (voiceState) {
                is VoiceUiState.Analyzing -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Text("Extraction des opérations…", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                is VoiceUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extras.danger.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = voiceState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = extras.danger,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                is VoiceUiState.Review -> {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (voiceState.usedAi) extras.accentContainer else MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(1.dp, if (voiceState.usedAi) extras.accent else MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (voiceState.usedAi) Icons.Rounded.AutoAwesome else Icons.Rounded.OfflineBolt,
                                        contentDescription = null,
                                        tint = if (voiceState.usedAi) extras.accent else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (voiceState.usedAi) "Gemini IA" else "Parseur local FR",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                            Text(
                                text = "${voiceState.drafts.count { it.selected }} sélectionnée(s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = extras.mutedText
                            )
                        }
                        if (!voiceState.statusNote.isNullOrBlank()) {
                            Text(voiceState.statusNote, style = MaterialTheme.typography.labelSmall, color = extras.mutedText)
                        }

                        voiceState.drafts.forEachIndexed { idx, draft ->
                            val signColor = when (draft.type) {
                                TransactionType.INCOME -> extras.income
                                TransactionType.TRANSFER -> extras.transfer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = draft.selected,
                                        onCheckedChange = { onToggleDraft(idx) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(draft.title, style = MaterialTheme.typography.titleMedium)
                                        val accountTrail = if (draft.type == TransactionType.TRANSFER && !draft.toAccountName.isNullOrBlank()) {
                                            "${draft.accountName} → ${draft.toAccountName}"
                                        } else {
                                            draft.accountName
                                        }
                                        Text(
                                            text = "${draft.categoryName} • $accountTrail • ${formatFriendlyDate(draft.dateEpochMs)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extras.mutedText
                                        )
                                    }
                                    AmountText(
                                        amount = if (draft.type == TransactionType.EXPENSE) -draft.amount else draft.amount,
                                        currency = state.currency,
                                        showSign = draft.type != TransactionType.TRANSFER,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = signColor
                                    )
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                                Text("Recommencer")
                            }
                            Button(
                                onClick = {
                                    onCommitDrafts()
                                },
                                enabled = voiceState.drafts.any { it.selected },
                                modifier = Modifier.weight(1f).testTag("voice_commit_button")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Enregistrer")
                            }
                        }
                    }
                }

                VoiceUiState.Idle -> Unit
            }
        }
    }
}
