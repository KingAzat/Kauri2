package com.example

import com.example.data.local.AccountEntity
import com.example.data.local.AccountKind
import com.example.data.local.CategoryEntity
import com.example.data.local.KauriRepository
import com.example.data.local.RecurrenceFrequency
import com.example.data.local.TransactionType
import com.example.service.CurrencyFormatter
import com.example.service.FinancialHealthService
import com.example.service.FrenchVoiceParser
import com.example.service.KauriCurrency
import com.example.service.SafeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class KauriDomainTest {
    private val sampleAccounts = listOf(
        AccountEntity(id = 1, name = "Espèces", kind = AccountKind.CASH, iconKey = "payments", colorHex = 0xFF14755C),
        AccountEntity(id = 2, name = "Wave", kind = AccountKind.WAVE, iconKey = "phone_android", colorHex = 0xFF1DA1F2),
        AccountEntity(id = 3, name = "Orange Money", kind = AccountKind.ORANGE_MONEY, iconKey = "bolt", colorHex = 0xFFFF6600),
        AccountEntity(id = 4, name = "Banque", kind = AccountKind.BANK, iconKey = "account_balance", colorHex = 0xFF094134),
        AccountEntity(id = 5, name = "Épargne", kind = AccountKind.SAVINGS, iconKey = "savings", colorHex = 0xFFB38B40)
    )

    private val sampleCategories = listOf(
        CategoryEntity(id = 1, name = "Alimentation", type = TransactionType.EXPENSE, iconKey = "restaurant", colorHex = 0xFFD96B38),
        CategoryEntity(id = 2, name = "Transport", type = TransactionType.EXPENSE, iconKey = "directions_car", colorHex = 0xFF2B7BB9),
        CategoryEntity(id = 3, name = "Santé", type = TransactionType.EXPENSE, iconKey = "local_hospital", colorHex = 0xFFC84630),
        CategoryEntity(id = 4, name = "Salaire", type = TransactionType.INCOME, iconKey = "work", colorHex = 0xFF12805C)
    )

    @Test
    fun safeCalculator_evaluatesExpressionsCorrectly() {
        assertEquals(4000.0, SafeCalculator.evaluate("2500+1500")!!, 0.001)
        assertEquals(16500.0, SafeCalculator.evaluate("10000*2-3500")!!, 0.001)
        assertEquals(1000.0, SafeCalculator.evaluate("(1500+500)/2")!!, 0.001)
        assertEquals(null, SafeCalculator.evaluate("10/0"))
    }

    @Test
    fun currencyFormatter_handlesFcfaAndDiscreetMode() {
        val xof = CurrencyFormatter.format(15000.0, KauriCurrency.XOF)
        assertTrue(xof.contains("FCFA"))
        assertTrue(xof.contains("15"))
        val masked = CurrencyFormatter.format(15000.0, KauriCurrency.XOF, discreet = true)
        assertTrue(masked.contains("••••••"))
    }

    @Test
    fun frenchVoiceParser_handlesWrittenNumbersAndShorthand() {
        assertEquals(15000.0, FrenchVoiceParser.extractAmount("quinze mille")!!, 0.001)
        assertEquals(2500.0, FrenchVoiceParser.extractAmount("deux mille cinq cents")!!, 0.001)
        assertEquals(5000.0, FrenchVoiceParser.extractAmount("5k")!!, 0.001)
        assertEquals(12500.0, FrenchVoiceParser.extractAmount("12,5k")!!, 0.001)
    }

    @Test
    fun frenchVoiceParser_parsesMultiExpenseSentence() {
        val drafts = FrenchVoiceParser.parse(
            "Taxi 2500 Wave, repas 3500 espèces",
            sampleAccounts,
            sampleCategories
        )
        assertEquals(2, drafts.size)
        assertEquals(2500.0, drafts[0].amount, 0.001)
        assertEquals("Wave", drafts[0].accountName)
        assertEquals("Transport", drafts[0].categoryName)

        assertEquals(3500.0, drafts[1].amount, 0.001)
        assertEquals("Espèces", drafts[1].accountName)
        assertEquals("Alimentation", drafts[1].categoryName)
    }

    @Test
    fun frenchVoiceParser_detectsYesterdayAndIncome() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 26, 12, 0, 0)
        }.timeInMillis
        val drafts = FrenchVoiceParser.parse(
            "Reçu salaire 250000 banque hier",
            sampleAccounts,
            sampleCategories,
            referenceTimeMs = now
        )
        assertEquals(1, drafts.size)
        assertEquals(TransactionType.INCOME, drafts[0].type)
        assertEquals("Banque", drafts[0].accountName)
        val parsedCal = Calendar.getInstance().apply { timeInMillis = drafts[0].dateEpochMs }
        assertEquals(25, parsedCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun recurringDate_advancesMonthlySafely() {
        val cal = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 15, 9, 0, 0) }
        val next = KauriRepository.advanceDueDate(cal.timeInMillis, RecurrenceFrequency.MONTHLY)
        val nextCal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(Calendar.FEBRUARY, nextCal.get(Calendar.MONTH))
        assertEquals(15, nextCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun healthScore_returnsValidRange() {
        val breakdown = FinancialHealthService.computeHealthScore(
            monthIncome = 450_000.0,
            monthExpense = 280_000.0,
            totalLiquidBalance = 1_200_000.0,
            budgetProgress = emptyList(),
            goals = emptyList(),
            yearMonth = "2026-12"
        )
        assertTrue(breakdown.score in 0..100)
        assertNotNull(breakdown.gradeLabel)
    }

    @Test
    fun frenchVoiceParser_handlesDotThousandsAndDecimals() {
        assertEquals(15000.0, FrenchVoiceParser.extractAmount("15.000 fcfa")!!, 0.001)
        assertEquals(2500.0, FrenchVoiceParser.extractAmount("2.500")!!, 0.001)
        assertEquals(1250000.0, FrenchVoiceParser.extractAmount("1.250.000")!!, 0.001)
        assertEquals(12.5, FrenchVoiceParser.extractAmount("12,50 eur")!!, 0.001)
    }

    @Test
    fun frenchVoiceParser_detectsTransferAccounts() {
        val drafts = FrenchVoiceParser.parse(
            "Virement 50k banque vers épargne",
            sampleAccounts,
            sampleCategories
        )
        assertEquals(1, drafts.size)
        assertEquals(TransactionType.TRANSFER, drafts[0].type)
        assertEquals(50000.0, drafts[0].amount, 0.001)
        assertEquals("Banque", drafts[0].accountName)
        assertEquals("Épargne", drafts[0].toAccountName)
    }

    @Test
    fun healthScore_returnsNeutralZeroWhenEmpty() {
        val breakdown = FinancialHealthService.computeHealthScore(
            monthIncome = 0.0,
            monthExpense = 0.0,
            totalLiquidBalance = 0.0,
            budgetProgress = emptyList(),
            goals = emptyList(),
            yearMonth = "2026-12"
        )
        assertEquals(0, breakdown.score)
        assertEquals("En attente", breakdown.gradeLabel)
    }
}
