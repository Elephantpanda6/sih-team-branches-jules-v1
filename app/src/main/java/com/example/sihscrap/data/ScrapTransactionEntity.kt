package com.example.sihscrap.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SyncStatus {
    PENDING_SYNC, SYNCED, FAILED
}

@Entity(tableName = "scrap_transactions")
data class ScrapTransactionEntity(
    @PrimaryKey val nonceId: String,
    val collectorToken: String,
    val categoryCode: String,
    val weightKg: Double,
    val rustPercentage: Float,
    val calculatedPayoutInr: Double,
    val latitude: Double,
    val longitude: Double,
    val status: SyncStatus,
    val isDuress: Boolean,
    val createdAt: Long
)
