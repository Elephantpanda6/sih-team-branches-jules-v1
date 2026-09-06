package com.example.sihscrap.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.sihscrap.data.ScrapDatabase
import com.example.sihscrap.data.SyncStatus
import com.example.sihscrap.proto.ScrapIntakePayload
import com.google.protobuf.ByteString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.io.OutputStream

class SyncTransactionWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val database = ScrapDatabase.getDatabase(applicationContext)
        val dao = database.scrapDao()
        val pendingTransactions = dao.getTransactionsByStatus(SyncStatus.PENDING_SYNC)

        if (pendingTransactions.isEmpty()) {
            return@withContext Result.success()
        }

        var allSuccessful = true

        for (transaction in pendingTransactions) {
            try {
                val payload = ScrapIntakePayload.newBuilder()
                    .setNonce(transaction.nonceId)
                    .setCollectorToken(transaction.collectorToken)
                    .setCategory(transaction.categoryCode)
                    .setWeightKg(transaction.weightKg.toFloat())
                    .setRustPercentage(transaction.rustPercentage)
                    .setPayoutInr(transaction.calculatedPayoutInr)
                    .setLatitude(transaction.latitude)
                    .setLongitude(transaction.longitude)
                    .setTimestampEpoch(transaction.createdAt)
                    .setDuressFlag(transaction.isDuress)
                    .setDigitalSignature(ByteString.EMPTY)
                    .build()

                val byteArray = payload.toByteArray()

                if (byteArray.size >= 310) {
                     allSuccessful = false
                     continue
                }

                val url = URL("https://example.com/api/v1/transactions/ingest")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/x-protobuf")
                connection.doOutput = true

                connection.outputStream.use { os: OutputStream ->
                    os.write(byteArray)
                }

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                    dao.updateStatus(transaction.nonceId, SyncStatus.SYNCED)
                } else {
                    allSuccessful = false
                }
            } catch (e: Exception) {
                allSuccessful = false
            }
        }

        return@withContext if (allSuccessful) Result.success() else Result.retry()
    }
}
