package com.example.financenotificationwebhook.parsers

import com.example.financenotificationwebhook.models.TransactionEvent
import com.example.financenotificationwebhook.utils.SecurityUtils
import java.text.DecimalFormatSymbols
import java.util.*

class NotificationParser {

    private val currencyPattern = Regex("(RUB|USD|EUR|GBP|KZT|BYN|UAH|\\$|€|£|₽)")
    private val amountPattern = Regex("[\\d\\s,]+\\.?\\d*")
    
    // Ключевые слова для определения типа операции
    private val purchaseKeywords = listOf("покупка", "purchase", "оплата", "payment", "списание", "charge", "магазин", "store")
    private val topUpKeywords = listOf("пополнение", "top.up", "top up", "зачисление", "deposit", "внесение")
    private val transferInKeywords = listOf("перевод зачислен", "transfer in", "incoming transfer", "получен перевод", "вам перевели")
    private val transferOutKeywords = listOf("перевод списан", "transfer out", "outgoing transfer", "отправлен перевод", "вы перевели")
    private val cashbackKeywords = listOf("кэшбэк", "cashback", "возврат", "return", "баллы", "points")
    private val withdrawalKeywords = listOf("снятие", "withdrawal", "cash", "наличные", "банкомат", "atm")

    fun parse(text: String, packageName: String): TransactionEvent? {
        val sanitizedText = SecurityUtils.sanitizeText(text)
        val lowerText = sanitizedText.lowercase(Locale.ROOT)

        // Определяем тип операции
        val type = determineTransactionType(lowerText)

        // Извлекаем сумму
        val amount = extractAmount(sanitizedText) ?: return null

        // Извлекаем валюту
        val currency = extractCurrency(sanitizedText) ?: "RUB"

        // Определяем банк по package name
        val bank = getBankName(packageName)

        // Формируем описание
        val description = createDescription(lowerText, type)

        return TransactionEvent(
            bank = bank,
            type = type,
            amount = amount,
            currency = currency,
            description = description,
            timestamp = System.currentTimeMillis(),
            packageName = packageName,
            rawText = null // rawText добавляется только если включена опция
        )
    }

    private fun determineTransactionType(text: String): String {
        return when {
            containsAny(text, purchaseKeywords) -> TransactionEvent.TYPE_PURCHASE
            containsAny(text, topUpKeywords) -> TransactionEvent.TYPE_TOP_UP
            containsAny(text, transferInKeywords) -> TransactionEvent.TYPE_TRANSFER_IN
            containsAny(text, transferOutKeywords) -> TransactionEvent.TYPE_TRANSFER_OUT
            containsAny(text, cashbackKeywords) -> TransactionEvent.TYPE_CASHBACK
            containsAny(text, withdrawalKeywords) -> TransactionEvent.TYPE_WITHDRAWAL
            else -> TransactionEvent.TYPE_UNKNOWN
        }
    }

    private fun containsAny(text: String, keywords: List<String>): Boolean {
        return keywords.any { text.contains(it, ignoreCase = true) }
    }

    private fun extractAmount(text: String): Double? {
        // Ищем все числа в тексте
        val matches = amountPattern.findAll(text)
        
        for (match in matches) {
            val value = match.value.trim()
            if (value.isEmpty()) continue
            
            // Удаляем пробелы и заменяем запятую на точку
            val normalized = value.replace("\\s".toRegex(), "").replace(',', '.')
            
            try {
                val amount = normalized.toDouble()
                // Фильтруем нереалистичные значения
                if (amount > 0 && amount < 100_000_000) {
                    return amount
                }
            } catch (e: NumberFormatException) {
                continue
            }
        }
        
        return null
    }

    private fun extractCurrency(text: String): String? {
        val match = currencyPattern.find(text)
        return when (match?.value) {
            "₽" -> "RUB"
            "\$" -> "USD"
            "€" -> "EUR"
            "£" -> "GBP"
            else -> match?.value?.uppercase(Locale.ROOT)
        }
    }

    private fun getBankName(packageName: String): String {
        return when {
            packageName.contains("sber") -> "SberBank"
            packageName.contains("tinkoff") -> "Tinkoff"
            packageName.contains("alfa") -> "Alfa-Bank"
            packageName.contains("vtb") -> "VTB"
            packageName.contains("raiffeisen") -> "Raiffeisen"
            packageName.contains("gazprom") -> "Gazprombank"
            packageName.contains("rosbank") -> "Rosbank"
            packageName.contains("open") -> "Open Bank"
            packageName.contains("toc") -> "Tinkoff"
            packageName.contains("bank") -> packageName
            else -> packageName
        }
    }

    private fun createDescription(text: String, type: String): String {
        // Удаляем суммы и валюты из описания
        var desc = text
            .replace(amountPattern, "")
            .replace(currencyPattern, "")
            .trim()
            .take(100) // Ограничиваем длину
        
        if (desc.isEmpty()) {
            desc = when (type) {
                TransactionEvent.TYPE_PURCHASE -> "Покупка"
                TransactionEvent.TYPE_TOP_UP -> "Пополнение"
                TransactionEvent.TYPE_TRANSFER_IN -> "Входящий перевод"
                TransactionEvent.TYPE_TRANSFER_OUT -> "Исходящий перевод"
                TransactionEvent.TYPE_CASHBACK -> "Кэшбэк"
                TransactionEvent.TYPE_WITHDRAWAL -> "Снятие наличных"
                else -> "Операция"
            }
        }
        
        return desc
    }
}
