package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DatabaseSnapshot
import com.example.data.local.RecurringTransactionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackupExportService {
    private fun exportDir(context: Context): File {
        return File(context.cacheDir, "exports").apply { mkdirs() }
    }

    fun exportCsvAndShare(
        context: Context,
        snapshot: DatabaseSnapshot,
        currency: KauriCurrency
    ): Result<String> {
        return runCatching {
            val accMap = snapshot.accounts.associateBy { it.id }
            val catMap = snapshot.categories.associateBy { it.id }
            val dateFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
            val sb = StringBuilder()
            // UTF-8 BOM for Excel French compatibility
            sb.append('\uFEFF')
            sb.appendLine("Date;Type;Titre;Catégorie;Compte;Compte destinataire;Montant (${currency.code});Note;Source")
            for (tx in snapshot.transactions) {
                val row = listOf(
                    dateFmt.format(Date(tx.dateEpochMs)),
                    tx.type,
                    csvEscape(tx.title),
                    csvEscape(catMap[tx.categoryId]?.name ?: ""),
                    csvEscape(accMap[tx.accountId]?.name ?: ""),
                    csvEscape(accMap[tx.toAccountId]?.name ?: ""),
                    String.format(Locale.FRANCE, "%.${currency.decimals}f", tx.amount),
                    csvEscape(tx.note),
                    tx.source
                ).joinToString(";")
                sb.appendLine(row)
            }
            val fileName = "kauri_export_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.csv"
            val file = File(exportDir(context), fileName)
            file.writeText(sb.toString(), Charsets.UTF_8)
            shareFile(context, file, "text/csv", "Exporter les transactions Kauri (CSV)")
            fileName
        }
    }

    fun exportJsonBackupAndShare(
        context: Context,
        snapshot: DatabaseSnapshot,
        currencyCode: String
    ): Result<String> {
        return runCatching {
            val root = JSONObject().apply {
                put("app", "Kauri")
                put("version", 1)
                put("exportedAtMs", System.currentTimeMillis())
                put("currency", currencyCode)
                put("accounts", JSONArray().apply {
                    snapshot.accounts.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("name", a.name)
                            put("kind", a.kind)
                            put("iconKey", a.iconKey)
                            put("colorHex", a.colorHex)
                            put("initialBalance", a.initialBalance)
                            put("isArchived", a.isArchived)
                            put("sortOrder", a.sortOrder)
                        })
                    }
                })
                put("categories", JSONArray().apply {
                    snapshot.categories.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("type", c.type)
                            put("iconKey", c.iconKey)
                            put("colorHex", c.colorHex)
                            put("isDefault", c.isDefault)
                        })
                    }
                })
                put("transactions", JSONArray().apply {
                    snapshot.transactions.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("title", t.title)
                            put("type", t.type)
                            put("amount", t.amount)
                            if (t.categoryId != null) put("categoryId", t.categoryId)
                            put("accountId", t.accountId)
                            if (t.toAccountId != null) put("toAccountId", t.toAccountId)
                            put("dateEpochMs", t.dateEpochMs)
                            put("note", t.note)
                            if (t.receiptUri != null) put("receiptUri", t.receiptUri)
                            if (t.recurringId != null) put("recurringId", t.recurringId)
                            put("source", t.source)
                            put("createdAtMs", t.createdAtMs)
                        })
                    }
                })
                put("budgets", JSONArray().apply {
                    snapshot.budgets.forEach { b ->
                        put(JSONObject().apply {
                            put("id", b.id)
                            put("categoryId", b.categoryId)
                            put("yearMonth", b.yearMonth)
                            put("limitAmount", b.limitAmount)
                            put("alerted80", b.alerted80)
                            put("alerted100", b.alerted100)
                        })
                    }
                })
                put("goals", JSONArray().apply {
                    snapshot.goals.forEach { g ->
                        put(JSONObject().apply {
                            put("id", g.id)
                            put("name", g.name)
                            put("targetAmount", g.targetAmount)
                            put("currentAmount", g.currentAmount)
                            if (g.targetDateEpochMs != null) put("targetDateEpochMs", g.targetDateEpochMs)
                            put("iconKey", g.iconKey)
                            put("colorHex", g.colorHex)
                            if (g.linkedAccountId != null) put("linkedAccountId", g.linkedAccountId)
                        })
                    }
                })
                put("recurring", JSONArray().apply {
                    snapshot.recurring.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("title", r.title)
                            put("type", r.type)
                            put("amount", r.amount)
                            if (r.categoryId != null) put("categoryId", r.categoryId)
                            put("accountId", r.accountId)
                            if (r.toAccountId != null) put("toAccountId", r.toAccountId)
                            put("frequency", r.frequency)
                            put("nextDueEpochMs", r.nextDueEpochMs)
                            if (r.lastGeneratedEpochMs != null) put("lastGeneratedEpochMs", r.lastGeneratedEpochMs)
                            put("note", r.note)
                            put("active", r.active)
                        })
                    }
                })
            }

            val fileName = "kauri_backup_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.json"
            val file = File(exportDir(context), fileName)
            file.writeText(root.toString(2), Charsets.UTF_8)
            shareFile(context, file, "application/json", "Sauvegarder les données Kauri (JSON)")
            fileName
        }
    }

    fun parseJsonBackup(context: Context, uri: Uri): Result<DatabaseSnapshot> {
        return runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Impossible de lire le fichier sélectionné.")

            val root = JSONObject(content)
            val accounts = mutableListOf<AccountEntity>()
            root.optJSONArray("accounts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    accounts.add(
                        AccountEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            kind = o.optString("kind", "CASH"),
                            iconKey = o.optString("iconKey", "payments"),
                            colorHex = o.optLong("colorHex", 0xFF0E5A47),
                            initialBalance = o.optDouble("initialBalance", 0.0),
                            isArchived = o.optBoolean("isArchived", false),
                            sortOrder = o.optInt("sortOrder", i)
                        )
                    )
                }
            }
            val categories = mutableListOf<CategoryEntity>()
            root.optJSONArray("categories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    categories.add(
                        CategoryEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            type = o.optString("type", "EXPENSE"),
                            iconKey = o.optString("iconKey", "category"),
                            colorHex = o.optLong("colorHex", 0xFF6E7D78),
                            isDefault = o.optBoolean("isDefault", false)
                        )
                    )
                }
            }
            val transactions = mutableListOf<TransactionEntity>()
            root.optJSONArray("transactions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    transactions.add(
                        TransactionEntity(
                            id = o.optLong("id", 0),
                            title = o.getString("title"),
                            type = o.optString("type", "EXPENSE"),
                            amount = o.getDouble("amount"),
                            categoryId = if (o.has("categoryId") && !o.isNull("categoryId")) o.getLong("categoryId") else null,
                            accountId = o.getLong("accountId"),
                            toAccountId = if (o.has("toAccountId") && !o.isNull("toAccountId")) o.getLong("toAccountId") else null,
                            dateEpochMs = o.optLong("dateEpochMs", System.currentTimeMillis()),
                            note = o.optString("note", ""),
                            receiptUri = o.optString("receiptUri", "").takeIf { it.isNotBlank() },
                            recurringId = if (o.has("recurringId") && !o.isNull("recurringId")) o.getLong("recurringId") else null,
                            source = o.optString("source", "MANUAL"),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
            val budgets = mutableListOf<BudgetEntity>()
            root.optJSONArray("budgets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    budgets.add(
                        BudgetEntity(
                            id = o.optLong("id", 0),
                            categoryId = o.getLong("categoryId"),
                            yearMonth = o.getString("yearMonth"),
                            limitAmount = o.getDouble("limitAmount"),
                            alerted80 = o.optBoolean("alerted80", false),
                            alerted100 = o.optBoolean("alerted100", false)
                        )
                    )
                }
            }
            val goals = mutableListOf<SavingsGoalEntity>()
            root.optJSONArray("goals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    goals.add(
                        SavingsGoalEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            targetAmount = o.getDouble("targetAmount"),
                            currentAmount = o.optDouble("currentAmount", 0.0),
                            targetDateEpochMs = if (o.has("targetDateEpochMs") && !o.isNull("targetDateEpochMs")) o.getLong("targetDateEpochMs") else null,
                            iconKey = o.optString("iconKey", "savings"),
                            colorHex = o.optLong("colorHex", 0xFF0E5A47),
                            linkedAccountId = if (o.has("linkedAccountId") && !o.isNull("linkedAccountId")) o.getLong("linkedAccountId") else null
                        )
                    )
                }
            }
            val recurring = mutableListOf<RecurringTransactionEntity>()
            root.optJSONArray("recurring")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    recurring.add(
                        RecurringTransactionEntity(
                            id = o.optLong("id", 0),
                            title = o.getString("title"),
                            type = o.optString("type", "EXPENSE"),
                            amount = o.getDouble("amount"),
                            categoryId = if (o.has("categoryId") && !o.isNull("categoryId")) o.getLong("categoryId") else null,
                            accountId = o.getLong("accountId"),
                            toAccountId = if (o.has("toAccountId") && !o.isNull("toAccountId")) o.getLong("toAccountId") else null,
                            frequency = o.optString("frequency", "MONTHLY"),
                            nextDueEpochMs = o.optLong("nextDueEpochMs", System.currentTimeMillis()),
                            lastGeneratedEpochMs = if (o.has("lastGeneratedEpochMs") && !o.isNull("lastGeneratedEpochMs")) o.getLong("lastGeneratedEpochMs") else null,
                            note = o.optString("note", ""),
                            active = o.optBoolean("active", true)
                        )
                    )
                }
            }
            DatabaseSnapshot(accounts, categories, transactions, budgets, goals, recurring)
        }
    }

    fun copyReceiptToInternalStorage(context: Context, sourceUri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "receipts").apply { mkdirs() }
            val dest = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\n", " ").replace("\r", " ")
        return if (clean.contains(";") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else clean
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
