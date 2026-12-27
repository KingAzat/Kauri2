package com.example.service

import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionType
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale

data class ParsedVoiceDraft(
    val title: String,
    val type: String,
    val amount: Double,
    val categoryId: Long?,
    val categoryName: String,
    val accountId: Long?,
    val accountName: String,
    val toAccountId: Long? = null,
    val toAccountName: String? = null,
    val dateEpochMs: Long,
    val note: String = "",
    val selected: Boolean = true,
    val engine: String = "LOCAL" // "AI" or "LOCAL"
)

/**
 * Deterministic offline French NLP parser for single or multi-item financial phrases.
 * Handles written French numbers ("quinze mille", "deux mille cinq cents"), shorthand ("5k", "12,5k"),
 * relative dates ("hier", "avant-hier", "il y a 3 jours"), payment methods (Wave, Orange Money, MTN, espèces),
 * and smart category/type matching.
 */
object FrenchVoiceParser {
    private val unitMap = mapOf(
        "zero" to 0, "un" to 1, "une" to 1, "deux" to 2, "trois" to 3,
        "quatre" to 4, "cinq" to 5, "six" to 6, "sept" to 7, "huit" to 8,
        "neuf" to 9, "dix" to 10, "onze" to 11, "douze" to 12, "treize" to 13,
        "quatorze" to 14, "quinze" to 15, "seize" to 16, "vingt" to 20, "vingts" to 20,
        "trente" to 30, "quarante" to 40, "cinquante" to 50, "soixante" to 60
    )

    private val categoryKeywords = mapOf(
        "alimentation" to listOf("repas", "dejeuner", "diner", "petit dejeuner", "petit-dejeuner", "resto", "restaurant", "maquis", "thieb", "poulet", "pizza", "burger", "sandwich", "cafe", "the", "pain", "boulangerie", "courses", "marche", "supermarche", "riz", "fruits", "legumes", "eau minerale", "boisson", "manger", "nourriture", "alimentation", "epice", "epicerie", "diner"),
        "transport" to listOf("taxi", "yango", "uber", "heetch", "bus", "car", "metro", "train", "moto", "zem", "woro", "transport", "carburant", "essence", "gasoil", "station", "parking", "peage", "billet", "trajet", "course"),
        "logement" to listOf("loyer", "maison", "appartement", "chambre", "studio", "caution", "logement", "menage", "reparation", "meuble"),
        "factures" to listOf("electricite", "senelec", "cie", "sonabel", "eau", "sde", "sen'eau", "onea", "facture", "gaz", "impot", "taxe", "assurance", "credit", "recharge", "airtime"),
        "sante" to listOf("pharmacie", "medicament", "medecin", "docteur", "hopital", "clinique", "analyse", "consultation", "dentiste", "optique", "sante"),
        "shopping" to listOf("vetement", "chemise", "pantalon", "chaussure", "sac", "robe", "shopping", "boutique", "telephone", "ecouteur", "accessoire", "coiffure", "coiffeur", "parfum", "cosmetique"),
        "loisirs" to listOf("cinema", "concert", "sortie", "bar", "plage", "jeu", "loisir", "sport", "salle", "gym", "voyage", "hotel", "cadeau", "fete"),
        "abonnements" to listOf("internet", "wifi", "fibre", "forfait", "netflix", "spotify", "canal", "canal+", "abonnement", "icloud", "youtube", "prime"),
        "famille" to listOf("famille", "maman", "papa", "frere", "soeur", "enfant", "ecole", "scolarite", "soutien", "tontine", "mariage", "bapteme", "envoi"),
        "salaire" to listOf("salaire", "paie", "remuneration", "virement salaire"),
        "freelance" to listOf("freelance", "mission", "client", "prestation", "acompte", "facture client", "contrat", "vente", "vendu"),
        "bonus" to listOf("bonus", "prime", "gratification", "cadeau recu", "remboursement", "rembourse", "dividende", "gain")
    )

    private val incomeTriggers = listOf(
        "recu", "salaire", "gagne", "encaisse", "rembourse", "remboursement",
        "prime", "bonus", "acompte", "revenu", "versement", "vendu", "vente", "paye par"
    )

    private val transferTriggers = listOf(
        "virement", "transfere", "transfert", "envoye vers", "depose sur", "mis sur", "deplace"
    )

    fun parse(
        rawText: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        referenceTimeMs: Long = System.currentTimeMillis()
    ): List<ParsedVoiceDraft> {
        if (rawText.isBlank()) return emptyList()

        val globalDate = extractDate(rawText, referenceTimeMs)
        val segments = splitSegments(rawText)
        val defaultAccount = accounts.firstOrNull { !it.isArchived }

        val drafts = mutableListOf<ParsedVoiceDraft>()
        for (segment in segments) {
            val cleaned = segment.trim()
            if (cleaned.length < 3) continue
            val norm = normalize(cleaned)
            val amount = extractAmount(norm) ?: continue
            if (amount <= 0.0) continue

            val segmentDate = extractDate(cleaned, referenceTimeMs).let {
                if (hasExplicitDateKeyword(norm)) it else globalDate
            }

            val type = detectType(norm)
            val matchedAccounts = detectAccounts(norm, accounts)
            val fromAccount = matchedAccounts.firstOrNull() ?: defaultAccount
            val toAccount = if (type == TransactionType.TRANSFER && matchedAccounts.size >= 2) {
                matchedAccounts[1]
            } else null

            val category = if (type == TransactionType.TRANSFER) null
            else detectCategory(norm, type, categories)

            val title = extractCleanTitle(cleaned, category?.name)

            drafts.add(
                ParsedVoiceDraft(
                    title = title,
                    type = type,
                    amount = amount,
                    categoryId = category?.id,
                    categoryName = category?.name ?: if (type == TransactionType.TRANSFER) "Virement" else "Non classé",
                    accountId = fromAccount?.id,
                    accountName = fromAccount?.name ?: "Espèces",
                    toAccountId = toAccount?.id,
                    toAccountName = toAccount?.name,
                    dateEpochMs = segmentDate,
                    note = "Saisie locale : \"$cleaned\"",
                    selected = true,
                    engine = "LOCAL"
                )
            )
        }
        return drafts
    }

    private fun splitSegments(text: String): List<String> {
        val replaced = text
            .replace(Regex("(?i)\\s+(?:puis|ensuite|et aussi)\\s+"), "|")
            .replace(Regex("\\s*[;\\n]+\\s*"), "|")
            .replace(Regex(",\\s+(?=[a-zA-Zéèêàâîïôûùç])"), "|")
            .replace(Regex("(?i)\\s+et\\s+(?=(?:j'ai\\s+)?[a-zA-Zéèêàâîïôûùç]+)"), "|")

        // Only split on "et" when sub-parts look like independent items with amounts.
        val rawParts = replaced.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        if (rawParts.size <= 1) return listOf(text)

        val merged = mutableListOf<String>()
        for (part in rawParts) {
            val partHasAmount = extractAmount(normalize(part)) != null
            if (!partHasAmount && merged.isNotEmpty()) {
                merged[merged.lastIndex] = merged.last() + " et " + part
            } else {
                merged.add(part)
            }
        }
        return merged
    }

    private fun detectType(norm: String): String {
        if (transferTriggers.any { norm.contains(it) }) return TransactionType.TRANSFER
        if (incomeTriggers.any { norm.contains(it) }) return TransactionType.INCOME
        return TransactionType.EXPENSE
    }

    private fun detectAccounts(norm: String, accounts: List<AccountEntity>): List<AccountEntity> {
        val active = accounts.filter { !it.isArchived }
        val found = mutableListOf<Pair<Int, AccountEntity>>()

        fun addMatch(idx: Int, account: AccountEntity) {
            if (found.none { it.second.id == account.id }) {
                found.add(idx to account)
            }
        }

        for (account in active) {
            val nameNorm = normalize(account.name)
            val directIdx = norm.indexOf(nameNorm)
            if (directIdx >= 0) {
                addMatch(directIdx, account)
                continue
            }
            val aliases = when (account.kind) {
                "CASH" -> listOf("espece", "especes", "cash", "liquide", "billet")
                "WAVE" -> listOf("wave")
                "ORANGE_MONEY" -> listOf("orange money", "orangemoney", "om")
                "MTN_MOMO" -> listOf("mtn", "momo", "mobile money")
                "BANK" -> listOf("banque", "compte bancaire", "virement bancaire", "ecobank", "sg", "bici", "boa")
                "CARD" -> listOf("carte", "cb", "visa", "mastercard")
                "SAVINGS" -> listOf("epargne", "livret", "coffre", "cagnotte")
                else -> emptyList()
            }
            for (alias in aliases) {
                val pattern = Regex("\\b${Regex.escape(alias)}\\b")
                val match = pattern.find(norm)
                if (match != null) {
                    addMatch(match.range.first, account)
                    break
                }
            }
        }
        return found.sortedBy { it.first }.map { it.second }
    }

    private fun detectCategory(
        norm: String,
        type: String,
        categories: List<CategoryEntity>
    ): CategoryEntity? {
        val candidates = categories.filter { it.type == type }
        if (candidates.isEmpty()) return null

        // Direct category name match
        for (cat in candidates) {
            val catNorm = normalize(cat.name)
            if (catNorm.length >= 3 && norm.contains(catNorm)) return cat
        }

        // Keyword dictionary match
        for ((key, keywords) in categoryKeywords) {
            if (keywords.any { kw -> Regex("\\b${Regex.escape(kw)}\\w*\\b").containsMatchIn(norm) }) {
                val matched = candidates.firstOrNull { normalize(it.name).contains(key) }
                if (matched != null) return matched
            }
        }

        return candidates.firstOrNull { normalize(it.name).contains("autre") } ?: candidates.first()
    }

    private fun hasExplicitDateKeyword(norm: String): Boolean {
        return norm.contains("hier") ||
            norm.contains("aujourd") ||
            norm.contains("il y a") ||
            Regex("\\b(lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\\b").containsMatchIn(norm)
    }

    fun extractDate(rawText: String, referenceTimeMs: Long = System.currentTimeMillis()): Long {
        val norm = normalize(rawText)
        val cal = Calendar.getInstance().apply { timeInMillis = referenceTimeMs }

        when {
            norm.contains("avant-hier") || norm.contains("avant hier") -> cal.add(Calendar.DAY_OF_YEAR, -2)
            norm.contains("hier") -> cal.add(Calendar.DAY_OF_YEAR, -1)
            norm.contains("aujourd'hui") || norm.contains("aujourdhui") -> Unit
            else -> {
                val daysAgoMatch = Regex("il y a\\s+(\\d+)\\s+jours?").find(norm)
                if (daysAgoMatch != null) {
                    val days = daysAgoMatch.groupValues[1].toIntOrNull() ?: 0
                    cal.add(Calendar.DAY_OF_YEAR, -days)
                } else {
                    val weekdays = mapOf(
                        "dimanche" to Calendar.SUNDAY,
                        "lundi" to Calendar.MONDAY,
                        "mardi" to Calendar.TUESDAY,
                        "mercredi" to Calendar.WEDNESDAY,
                        "jeudi" to Calendar.THURSDAY,
                        "vendredi" to Calendar.FRIDAY,
                        "samedi" to Calendar.SATURDAY
                    )
                    for ((dayName, dayConst) in weekdays) {
                        if (Regex("\\b$dayName\\b").containsMatchIn(norm)) {
                            val currentDow = cal.get(Calendar.DAY_OF_WEEK)
                            var diff = currentDow - dayConst
                            if (diff <= 0) diff += 7
                            cal.add(Calendar.DAY_OF_YEAR, -diff)
                            break
                        }
                    }
                }
            }
        }
        return cal.timeInMillis
    }

    /**
     * Extracts numeric amounts including shorthand ("5k", "12,5k"), grouped digits ("15 000", "2.500"),
     * currency suffixes ("2500f", "1500 fcfa"), and French written numbers ("quinze mille", "deux mille cinq cents").
     */
    fun extractAmount(normalizedInput: String): Double? {
        val norm = normalizedInput
            .replace("\u00A0", " ")
            .replace(Regex("il y a\\s+\\d+\\s+jours?"), " ")

        // 1. Shorthand k / mille suffix e.g. "5k", "12,5k", "2.5 k"
        Regex("(\\d+(?:[.,]\\d+)?)\\s*k\\b").find(norm)?.let { match ->
            val num = match.groupValues[1].replace(",", ".").toDoubleOrNull()
            if (num != null) return num * 1000.0
        }

        // 2. Numeric with optional thousand separators (space or dot, e.g. "15 000", "2.500") or decimal ("12,50", "12.5")
        Regex("(\\d{1,3}(?:[\\s.]\\d{3})+(?:,\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)\\s*(?:f|fcfa|cfa|xof|xaf|eur|euro|euros|usd|dh|chf|\\$|€)?")
            .findAll(norm)
            .mapNotNull { match ->
                val raw = match.groupValues[1]
                val normalizedNum = if (Regex("^\\d{1,3}(?:\\.\\d{3})+(?:,\\d{1,2})?$").matches(raw)) {
                    raw.replace(".", "").replace(",", ".")
                } else {
                    raw.replace(" ", "").replace(",", ".")
                }
                normalizedNum.toDoubleOrNull()
            }
            .firstOrNull { it > 0.0 }
            ?.let { return it }

        // 3. French written number parsing
        return parseFrenchWrittenNumber(norm)
    }

    private fun parseFrenchWrittenNumber(norm: String): Double? {
        val tokens = norm
            .replace("-", " ")
            .replace("'", " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        var total = 0L
        var current = 0L
        var foundAny = false
        var started = false

        var i = 0
        while (i < tokens.size) {
            val w = tokens[i]
            val next = tokens.getOrNull(i + 1)

            // Handle compound "quatre vingt(s)"
            if (w == "quatre" && (next == "vingt" || next == "vingts")) {
                current += 80
                foundAny = true
                started = true
                i += 2
                continue
            }

            when {
                w == "et" && started -> Unit
                w in unitMap -> {
                    current += unitMap[w]!!
                    foundAny = true
                    started = true
                }
                w == "cent" || w == "cents" -> {
                    current = if (current == 0L) 100L else current * 100L
                    foundAny = true
                    started = true
                }
                w == "mille" -> {
                    val mult = if (current == 0L) 1L else current
                    total += mult * 1_000L
                    current = 0L
                    foundAny = true
                    started = true
                }
                w == "million" || w == "millions" -> {
                    val mult = if (current == 0L) 1L else current
                    total += mult * 1_000_000L
                    current = 0L
                    foundAny = true
                    started = true
                }
                started && w in setOf("franc", "francs", "cfa", "fcfa", "euro", "euros", "dollar", "dollars", "dirham", "dirhams") -> {
                    break
                }
                started -> break
            }
            i++
        }

        val value = total + current
        return if (foundAny && value > 0L) value.toDouble() else null
    }

    private fun extractCleanTitle(segment: String, fallbackCategory: String?): String {
        var title = segment.trim()
        // Strip leading conversational French fillers
        title = title.replace(
            Regex("(?i)^(j'ai\\s+(?:paye|payé|depense|dépensé|achete|acheté|recu|reçu|fait|eu)|paye|payé|depense|dépensé|achete|acheté|ajout(?:e|er))\\s+(?:un|une|des|du|de la|de l'|le|la|les)?\\s*"),
            ""
        )
        // Remove explicit trailing payment method phrases & amounts
        title = title.replace(Regex("(?i)\\b(par|avec|via|sur|en|depuis)\\s+(wave|orange\\s+money|om|mtn|momo|especes|espèces|cash|liquide|banque|carte|epargne|épargne)\\b"), "")
        title = title.replace(Regex("(?i)\\b(hier|avant-hier|aujourd'hui|aujourdhui)\\b"), "")
        title = title.replace(Regex("(?i)\\b\\d{1,3}(?:\\s\\d{3})*(?:[.,]\\d+)?\\s*(k|f|fcfa|cfa|xof|xaf|eur|euros?|usd|dh|chf|€|\\$)?\\b"), "")
        title = title.replace(Regex("\\s{2,}"), " ").trim(' ', ',', ';', '-', '.')

        if (title.length < 2) {
            return fallbackCategory ?: "Opération"
        }
        return title.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.FRANCE) else it.toString() }
    }

    fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.FRANCE)
            .trim()
    }
}
