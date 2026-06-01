package com.example.financenotificationwebhook

import android.content.Context
import android.content.SharedPreferences

class SettingsManager(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var webhookUrl: String
        get() = prefs.getString(KEY_WEBHOOK_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_WEBHOOK_URL, value).apply()

    var chatId: String
        get() = prefs.getString(KEY_CHAT_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CHAT_ID, value).apply()

    var secretToken: String
        get() = prefs.getString(KEY_SECRET_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SECRET_TOKEN, value).apply()

    var allowedPackages: String
        get() = prefs.getString(KEY_ALLOWED_PACKAGES, "") ?: ""
        set(value) = prefs.edit().putString(KEY_ALLOWED_PACKAGES, value).apply()

    var enableSending: Boolean
        get() = prefs.getBoolean(KEY_ENABLE_SENDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ENABLE_SENDING, value).apply()

    var sendRawText: Boolean
        get() = prefs.getBoolean(KEY_SEND_RAW_TEXT, false)
        set(value) = prefs.edit().putBoolean(KEY_SEND_RAW_TEXT, value).apply()

    fun getAllowedPackagesList(): List<String> {
        return allowedPackages.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun isPackageAllowed(packageName: String): Boolean {
        val allowedList = getAllowedPackagesList()
        if (allowedList.isEmpty()) return false
        return allowedList.any { packageName.contains(it, ignoreCase = true) || it.contains(packageName, ignoreCase = true) }
    }

    fun buildTelegramUrl(): String {
        val url = webhookUrl
        val chat = chatId
        
        // Если URL уже полный (содержит chat_id), возвращаем его
        if (url.contains("chat_id=")) {
            return url
        }
        
        // Если URL пустой, возвращаем пустую строку
        if (url.isBlank()) {
            return ""
        }
        
        // Добавляем chat_id к URL
        return if (chat.isNotBlank()) {
            "$url?chat_id=$chat"
        } else {
            url
        }
    }

    companion object {
        private const val PREFS_NAME = "finance_webhook_settings"
        private const val KEY_WEBHOOK_URL = "webhook_url"
        private const val KEY_CHAT_ID = "chat_id"
        private const val KEY_SECRET_TOKEN = "secret_token"
        private const val KEY_ALLOWED_PACKAGES = "allowed_packages"
        private const val KEY_ENABLE_SENDING = "enable_sending"
        private const val KEY_SEND_RAW_TEXT = "send_raw_text"
    }
}
