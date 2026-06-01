package com.example.financenotificationwebhook

import android.app.Notification
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.financenotificationwebhook.clients.WebhookClient
import com.example.financenotificationwebhook.log.LocalLogManager
import com.example.financenotificationwebhook.models.TransactionEvent
import com.example.financenotificationwebhook.parsers.NotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotificationListenerService : NotificationListenerService() {
    
    private val parser = NotificationParser()
    private val webhookClient = WebhookClient()
    private lateinit var settingsManager: SettingsManager
    private lateinit var logManager: LocalLogManager
    
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        settingsManager = SettingsManager(this)
        logManager = LocalLogManager(this)
        Log.d(TAG, "NotificationListenerService created")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        
        if (sbn == null) return
        
        // Проверяем, включена ли отправка
        if (!settingsManager.enableSending) {
            Log.d(TAG, "Sending is disabled")
            return
        }
        
        val packageName = sbn.packageName
        
        // Проверяем, разрешён ли пакет
        if (!settingsManager.isPackageAllowed(packageName)) {
            Log.d(TAG, "Package not allowed: $packageName")
            return
        }
        
        // Извлекаем текст уведомления
        val notificationText = extractNotificationText(sbn.notification.extras)
        
        if (notificationText.isNullOrBlank()) {
            Log.d(TAG, "No text in notification")
            return
        }
        
        Log.d(TAG, "Processing notification from $packageName: $notificationText")
        
        // Парсим уведомление
        val event = parser.parse(notificationText, packageName) ?: run {
            Log.d(TAG, "Failed to parse notification")
            return
        }
        
        // Добавляем rawText если включено
        val finalEvent = if (settingsManager.sendRawText) {
            event.copy(rawText = notificationText)
        } else {
            event
        }
        
        // Сохраняем в локальный лог
        logManager.addEvent(finalEvent)
        
        // Отправляем на webhook
        serviceScope.launch {
            val url = settingsManager.buildTelegramUrl()
            
            if (url.isBlank()) {
                Log.e(TAG, "Webhook URL is empty")
                return@launch
            }
            
            val secretToken = settingsManager.secretToken.takeIf { it.isNotBlank() }
            
            val result = webhookClient.send(url, secretToken, finalEvent)
            
            result.fold(
                onSuccess = { response ->
                    Log.d(TAG, "Webhook sent successfully: $response")
                },
                onFailure = { error ->
                    Log.e(TAG, "Webhook send failed: ${error.message}")
                }
            )
        }
    }

    private fun extractNotificationText(extras: Bundle): String? {
        // Пробуем разные ключи для получения текста
        return extras.getString("android.text")
            ?: extras.getString("android.title")?.let { title ->
                extras.getString("android.text")?.let { text -> "$title: $text" }
                    ?: title
            }
            ?: extras.getString("android.bigText")
            ?: extras.getString("android.infoText")
            ?: extras.getString("android.subText")
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        // Можно добавить логику при удалении уведомления
    }

    companion object {
        private const val TAG = "NotificationListener"
    }
}
