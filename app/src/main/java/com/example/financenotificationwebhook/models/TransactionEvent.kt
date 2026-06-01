package com.example.financenotificationwebhook.models

import com.google.gson.annotations.SerializedName

data class TransactionEvent(
    @SerializedName("bank") val bank: String,
    @SerializedName("type") val type: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("currency") val currency: String,
    @SerializedName("description") val description: String,
    @SerializedName("timestamp") val timestamp: Long,
    @SerializedName("packageName") val packageName: String,
    @SerializedName("rawText") val rawText: String? = null
) {
    companion object {
        const val TYPE_PURCHASE = "purchase"
        const val TYPE_TOP_UP = "top_up"
        const val TYPE_TRANSFER_IN = "transfer_in"
        const val TYPE_TRANSFER_OUT = "transfer_out"
        const val TYPE_CASHBACK = "cashback"
        const val TYPE_WITHDRAWAL = "withdrawal"
        const val TYPE_UNKNOWN = "unknown"
    }
}
