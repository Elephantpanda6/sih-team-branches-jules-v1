package com.example.sihscrap.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ScrapDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: ScrapTransactionEntity)

    @Query("SELECT * FROM scrap_transactions WHERE status = :status")
    suspend fun getTransactionsByStatus(status: SyncStatus): List<ScrapTransactionEntity>

    @Query("UPDATE scrap_transactions SET status = :newStatus WHERE nonceId = :nonceId")
    suspend fun updateStatus(nonceId: String, newStatus: SyncStatus)
}
