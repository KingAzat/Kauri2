package com.example.service

import android.util.Log
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "GeminiVoiceAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_AUDIO_BYTES = 18 * 1024 * 1024L // Stay well under 20MB limit

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

sealed interface VoiceParseResult {
    data class Success(
        val drafts: List<ParsedVoiceDraft>,
        val transcript: String,
        val usedAi: Boolean,
        val statusNote: String? = null
    ) : VoiceParseResult

    data class Error(val message: String) : VoiceParseResult
}

sealed interface AiTestResult {
    data class Connected(val latencyMs: Long, val message: String) : AiTestResult
    data class Failed(val message: String) : AiTestResult
}

/**
 * Hybrid voice & text transaction extraction powered by Firebase AI Logic (Gemini).
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with split-timeout failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL), structured JSON via Schema.obj,
 * and automatic transparent fallback to FrenchVoiceParser when offline or unavailable.
 */
class GeminiVoiceAiService {
    private val transactionItemSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Libellé court en français de l'opération"),
            "type" to Schema.enumeration(
                values = listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER),
                description = "Type d'opération financière"
            ),
            "amount" to Schema.double(description = "Montant numérique strictement positif"),
            "categoryName" to Schema.string(description = "Nom exact de la catégorie la plus proche parmi celles fournies"),
            "accountName" to Schema.string(description = "Nom exact du compte source parmi ceux fournis"),
            "toAccountName" to Schema.string(description = "Nom du compte destinataire pour un virement uniquement", nullable = true),
            "dateIso" to Schema.string(description = "Date au format YYYY-MM-DD"),
            "note" to Schema.string(description = "Détail optionnel ou marchand", nullable = true)
        ),
        optionalProperties = listOf("toAccountName", "note")
    )

    private val responseSchemaObj = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(description = "Transcription exacte en français de la demande utilisateur"),
            "transactions" to Schema.array(
                items = transactionItemSchema,
                description = "Liste de toutes les opérations détectées dans la phrase"
            )
        )
    )

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = responseSchemaObj
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = structuredConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val pingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 128
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryStructuredModel,
        fallback: GenerativeModel = fallbackStructuredModel,
        block: suspend (GenerativeModel) -> T
    ): Pair<String, T> {
        try {
            return PRIMARY_MODEL to withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back to $FALLBACK_MODEL", e)
        }
        return FALLBACK_MODEL to withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildSystemPrompt(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        currencyCode: String
    ): String {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val activeAccounts = accounts.filter { !it.isArchived }.joinToString(", ") { "${it.name} (${it.kind})" }
        val expenseCats = categories.filter { it.type == TransactionType.EXPENSE }.joinToString(", ") { it.name }
        val incomeCats = categories.filter { it.type == TransactionType.INCOME }.joinToString(", ") { it.name }

        return """
            Tu es l'assistant vocal financier de l'application Kauri.
            Date du jour : $today. Devise par défaut : $currencyCode.
            Comptes disponibles : $activeAccounts.
            Catégories de dépenses : $expenseCats.
            Catégories de revenus : $incomeCats.

            Extrais TOUTES les opérations financières mentionnées (dépenses multiples, revenus, virements).
            - Convertis les nombres français écrits ou familiers ("quinze mille" -> 15000, "5k" -> 5000, "deux mille cinq cents" -> 2500).
            - Résous les dates relatives ("hier", "avant-hier", "lundi dernier", "il y a 3 jours") en YYYY-MM-DD par rapport à $today.
            - Associe exactement categoryName et accountName aux listes ci-dessus quand possible.
            - Si le compte n'est pas précisé, choisis le premier compte disponible.
            - Pour les virements entre deux comptes, type="TRANSFER" et renseigne accountName et toAccountName.
            - Retourne le JSON strict correspondant au schéma.
        """.trimIndent()
    }

    suspend fun parseText(
        text: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        currencyCode: String,
        preferAi: Boolean
    ): VoiceParseResult {
        if (text.isBlank()) {
            return VoiceParseResult.Error("Veuillez saisir ou dicter une phrase.")
        }

        if (!preferAi) {
            val local = FrenchVoiceParser.parse(text, accounts, categories)
            return if (local.isNotEmpty()) {
                VoiceParseResult.Success(local, text, usedAi = false, statusNote = "Analyse locale hors-ligne")
            } else {
                VoiceParseResult.Error("Aucun montant détecté par le parseur local. Exemple : « Taxi 2500 Wave ».")
            }
        }

        return try {
            val prompt = content {
                text(buildSystemPrompt(accounts, categories, currencyCode))
                text("Phrase de l'utilisateur : \"$text\"")
            }
            val (modelUsed, jsonStr) = streamStructuredJson(prompt)
            if (jsonStr.isBlank()) {
                return fallbackToLocal(text, accounts, categories, "Réponse IA vide — bascule sur le parseur local FR.")
            }
            val parsed = decodeAiResponse(jsonStr, accounts, categories, defaultTranscript = text, modelUsed = modelUsed)
            if (parsed.drafts.isEmpty()) {
                val local = FrenchVoiceParser.parse(text, accounts, categories)
                if (local.isNotEmpty()) {
                    VoiceParseResult.Success(local, text, usedAi = false, statusNote = "Complété par le parseur local FR")
                } else {
                    VoiceParseResult.Error("Aucune opération reconnue dans cette phrase.")
                }
            } else {
                parsed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI text parse timed out", e)
            fallbackToLocal(text, accounts, categories, "Délai IA dépassé — bascule sur le parseur local FR.")
        } catch (e: Exception) {
            Log.e(TAG, "AI text parse failed", e)
            fallbackToLocal(
                text,
                accounts,
                categories,
                "IA indisponible (${e.localizedMessage?.take(60) ?: "hors-ligne"}) — parseur local FR utilisé."
            )
        }
    }

    suspend fun parseAudio(
        audioFile: File,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        currencyCode: String
    ): VoiceParseResult {
        if (!audioFile.exists() || audioFile.length() == 0L) {
            return VoiceParseResult.Error("Enregistrement audio vide.")
        }
        if (audioFile.length() > MAX_INLINE_AUDIO_BYTES) {
            return VoiceParseResult.Error("Audio trop volumineux (> 18 Mo). Raccourcissez votre dictée.")
        }

        return try {
            val bytes = audioFile.readBytes()
            val prompt = content {
                text(buildSystemPrompt(accounts, categories, currencyCode))
                text("Transcris précisément cet enregistrement vocal en français dans le champ transcript puis extrais toutes les opérations financières.")
                inlineData(bytes, "audio/mp4")
            }
            val (modelUsed, jsonStr) = streamStructuredJson(prompt)
            if (jsonStr.isBlank()) {
                return VoiceParseResult.Error("Réponse audio IA vide. Réessayez plus distinctement.")
            }
            val parsed = decodeAiResponse(jsonStr, accounts, categories, defaultTranscript = "", modelUsed = modelUsed)
            if (parsed.drafts.isEmpty()) {
                VoiceParseResult.Error("Aucune opération détectée dans l'audio. Réessayez plus distinctement.")
            } else {
                parsed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI audio parse timed out", e)
            VoiceParseResult.Error("Délai d'analyse audio dépassé. Réessayez ou utilisez la saisie texte.")
        } catch (e: Exception) {
            Log.e(TAG, "AI audio parse failed", e)
            VoiceParseResult.Error("Erreur d'analyse audio Gemini : ${e.localizedMessage ?: "vérifiez votre connexion."}")
        }
    }

    suspend fun testConnection(): AiTestResult {
        val start = System.currentTimeMillis()
        return try {
            val reply = withTimeout(15_000L) {
                val sb = StringBuilder()
                pingModel.generateContentStream("Réponds uniquement par : OK").collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString().trim()
            }
            val latency = System.currentTimeMillis() - start
            if (reply.isNotBlank()) {
                AiTestResult.Connected(latency, "Gemini actif via Firebase AI Logic (${latency} ms)")
            } else {
                AiTestResult.Failed("Réponse vide du modèle Gemini.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI ping timed out", e)
            AiTestResult.Failed("Délai dépassé lors du test Gemini.")
        } catch (e: Exception) {
            Log.e(TAG, "AI ping failed", e)
            AiTestResult.Failed(e.localizedMessage ?: "Impossible de joindre Gemini.")
        }
    }

    private suspend fun streamStructuredJson(prompt: Content): Pair<String, String> {
        return runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) buffer.append(text)
            }
            buffer.toString()
        }
    }

    private fun decodeAiResponse(
        rawJson: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        defaultTranscript: String,
        modelUsed: String
    ): VoiceParseResult.Success {
        val json = JSONObject(rawJson)
        val transcript = json.optString("transcript", defaultTranscript).ifBlank { defaultTranscript }
        val array = json.optJSONArray("transactions")
        val isoParser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val defaultAccount = accounts.firstOrNull { !it.isArchived }
        val drafts = mutableListOf<ParsedVoiceDraft>()

        if (array != null) {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val amount = item.optDouble("amount", 0.0)
                if (amount <= 0.0) continue

                val type = item.optString("type", TransactionType.EXPENSE)
                    .takeIf { it in setOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER) }
                    ?: TransactionType.EXPENSE

                val catName = item.optString("categoryName", "")
                val matchedCat = if (type == TransactionType.TRANSFER) null else {
                    categories.firstOrNull {
                        it.type == type && FrenchVoiceParser.normalize(it.name) == FrenchVoiceParser.normalize(catName)
                    } ?: categories.firstOrNull {
                        it.type == type && FrenchVoiceParser.normalize(it.name).contains(FrenchVoiceParser.normalize(catName).take(5))
                    } ?: categories.firstOrNull { it.type == type && it.name.contains("Autre", ignoreCase = true) }
                        ?: categories.firstOrNull { it.type == type }
                }

                val accName = item.optString("accountName", "")
                val matchedAcc = accounts.firstOrNull {
                    !it.isArchived && FrenchVoiceParser.normalize(it.name) == FrenchVoiceParser.normalize(accName)
                } ?: accounts.firstOrNull {
                    !it.isArchived && FrenchVoiceParser.normalize(accName).isNotBlank() &&
                        FrenchVoiceParser.normalize(it.name).contains(FrenchVoiceParser.normalize(accName))
                } ?: defaultAccount

                val toAccName = item.optString("toAccountName", "").takeIf { it.isNotBlank() && it != "null" }
                val matchedToAcc = if (type == TransactionType.TRANSFER && toAccName != null) {
                    val toNorm = FrenchVoiceParser.normalize(toAccName)
                    accounts.firstOrNull {
                        !it.isArchived && FrenchVoiceParser.normalize(it.name) == toNorm
                    } ?: accounts.firstOrNull {
                        !it.isArchived && toNorm.isNotBlank() &&
                            FrenchVoiceParser.normalize(it.name).contains(toNorm)
                    }
                } else null

                val dateIso = item.optString("dateIso", "")
                val dateMs = try {
                    if (dateIso.isNotBlank()) isoParser.parse(dateIso)?.time ?: System.currentTimeMillis()
                    else System.currentTimeMillis()
                } catch (_: Exception) {
                    System.currentTimeMillis()
                }

                val title = item.optString("title", matchedCat?.name ?: "Opération").ifBlank { "Opération" }
                val note = item.optString("note", "").takeIf { it.isNotBlank() && it != "null" }.orEmpty()

                drafts.add(
                    ParsedVoiceDraft(
                        title = title,
                        type = type,
                        amount = amount,
                        categoryId = matchedCat?.id,
                        categoryName = matchedCat?.name ?: if (type == TransactionType.TRANSFER) "Virement" else "Non classé",
                        accountId = matchedAcc?.id,
                        accountName = matchedAcc?.name ?: "Espèces",
                        toAccountId = matchedToAcc?.id,
                        toAccountName = matchedToAcc?.name,
                        dateEpochMs = dateMs,
                        note = note,
                        selected = true,
                        engine = "AI"
                    )
                )
            }
        }
        return VoiceParseResult.Success(
            drafts = drafts,
            transcript = transcript,
            usedAi = true,
            statusNote = "Analysé par Gemini IA ($modelUsed)"
        )
    }

    private fun fallbackToLocal(
        text: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        note: String
    ): VoiceParseResult {
        val local = FrenchVoiceParser.parse(text, accounts, categories)
        return if (local.isNotEmpty()) {
            VoiceParseResult.Success(local, text, usedAi = false, statusNote = note)
        } else {
            VoiceParseResult.Error("$note Aucun montant local détecté.")
        }
    }
}
