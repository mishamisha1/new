package com.example.financenotificationwebhook.clients

import com.example.financenotificationwebhook.models.TransactionEvent
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class WebhookClient {
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()
    
    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Отправляет событие на webhook
     * @param url URL webhook (обязательно HTTPS)
     * @param secretToken Secret token (опционально)
     * @param event Событие для отправки
     * @return true если успешно, false иначе
     */
    suspend fun send(
        url: String,
        secretToken: String?,
        event: TransactionEvent
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Проверяем HTTPS
            if (!url.startsWith("https://")) {
                return@withContext Result.failure(Exception("Only HTTPS URLs are allowed"))
            }

            val json = gson.toJson(event)
            
            val requestBuilder = Request.Builder()
                .url(url)
                .post(json.toRequestBody(jsonMediaType))
                .addHeader("Content-Type", "application/json")
            
            // Добавляем secret token если указан
            if (!secretToken.isNullOrBlank()) {
                requestBuilder.addHeader("X-Webhook-Secret", secretToken)
            }

            val request = requestBuilder.build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(response.body?.string() ?: "OK")
                } else {
                    Result.failure(Exception("HTTP ${response.code}: ${response.message}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Тестовая отправка простого сообщения
     */
    suspend fun testConnection(url: String, secretToken: String?): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!url.startsWith("https://")) {
                return@withContext Result.failure(Exception("Only HTTPS URLs are allowed"))
            }

            val testJson = """{"test": true, "timestamp": ${System.currentTimeMillis()}}"""
            
            val requestBuilder = Request.Builder()
                .url(url)
                .post(testJson.toRequestBody(jsonMediaType))
                .addHeader("Content-Type", "application/json")
            
            if (!secretToken.isNullOrBlank()) {
                requestBuilder.addHeader("X-Webhook-Secret", secretToken)
            }

            val request = requestBuilder.build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success("Success!")
                } else {
                    Result.failure(Exception("HTTP ${response.code}: ${response.message}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
