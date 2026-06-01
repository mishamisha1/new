package com.example.financenotificationwebhook.log

import android.content.Context
import android.content.SharedPreferences
import com.example.financenotificationwebhook.models.TransactionEvent
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class LocalLogManager(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val maxLogSize = 100

    fun addEvent(event: TransactionEvent) {
        val events = getEvents().toMutableList()
        
        // Добавляем в начало списка
        events.add(0, event)
        
        // Ограничиваем размер лога
        while (events.size > maxLogSize) {
            events.removeAt(events.size - 1)
        }
        
        saveEvents(events)
    }

    fun getEvents(): List<TransactionEvent> {
        val json = prefs.getString(KEY_EVENTS, null) ?: return emptyList()
        val type = object : TypeToken<List<TransactionEvent>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun clearLogs() {
        prefs.edit().remove(KEY_EVENTS).apply()
    }

    fun getEventCount(): Int {
        return getEvents().size
    }

    private fun saveEvents(events: List<TransactionEvent>) {
        val json = gson.toJson(events)
        prefs.edit().putString(KEY_EVENTS, json).apply()
    }

    companion object {
        private const val PREFS_NAME = "finance_webhook_logs"
        private const val KEY_EVENTS = "events"
    }
}
