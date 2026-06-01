package com.example.financenotificationwebhook.utils

import java.util.regex.Pattern

object SecurityUtils {
    // Паттерны для чувствительных данных
    private val otpPattern = Pattern.compile("\\b\\d{4,6}\\b")
    private val cardNumberPattern = Pattern.compile("\\b\\d{13,19}\\b")
    private val cvvPattern = Pattern.compile("\\bCVV[=: ]?\\d{3,4}\\b", Pattern.CASE_INSENSITIVE)
    private val passwordPattern = Pattern.compile("\\b(password|passwd|pwd)[=: ]?\\S+", Pattern.CASE_INSENSITIVE)
    private val pinPattern = Pattern.compile("\\bPIN[=: ]?\\d{4,6}\\b", Pattern.CASE_INSENSITIVE)
    private val smsCodePattern = Pattern.compile("\\b(SMS|sms|code)[=: ]?\\d{4,8}\\b", Pattern.CASE_INSENSITIVE)

    /**
     * Очищает текст от чувствительных данных
     */
    fun sanitizeText(text: String): String {
        var result = text

        // Удаляем CVV коды
        result = cvvPattern.matcher(result).replaceAll("[CVV_REDACTED]")

        // Удаляем пароли
        result = passwordPattern.matcher(result).replaceAll("[PASSWORD_REDACTED]")

        // Удаляем PIN коды
        result = pinPattern.matcher(result).replaceAll("[PIN_REDACTED]")

        // Удаляем SMS коды
        result = smsCodePattern.matcher(result).replaceAll("[CODE_REDACTED]")

        return result
    }

    /**
     * Проверяет, содержит ли текст чувствительные данные (OTP, пароли и т.д.)
     */
    fun containsSensitiveData(text: String): Boolean {
        return otpPattern.matcher(text).find() ||
                cardNumberPattern.matcher(text).find() ||
                cvvPattern.matcher(text).find() ||
                passwordPattern.matcher(text).find() ||
                pinPattern.matcher(text).find() ||
                smsCodePattern.matcher(text).find()
    }

    /**
     * Маскирует номер карты, оставляя только последние 4 цифры
     */
    fun maskCardNumber(cardNumber: String): String {
        if (cardNumber.length < 5) return "***"
        return "*".repeat(cardNumber.length - 4) + cardNumber.takeLast(4)
    }
}
