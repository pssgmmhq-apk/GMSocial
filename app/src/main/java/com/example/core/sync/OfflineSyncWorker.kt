package com.example.core.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.database.PssgmmDatabase
import com.example.core.network.NetworkResult
import com.example.core.network.SendMessagePayload
import com.example.core.network.SupabaseClient
import com.example.core.security.KeystoreSessionVault

/**
 * Flushes queued offline outgoing messages to Supabase Environment A when network is available.
 * Never marks a message SENT unless the real server request succeeds.
 */
class OfflineSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = PssgmmDatabase.getInstance(applicationContext)
        val dao = db.pssgmmDao()
        val vault = KeystoreSessionVault(applicationContext)
        val session = vault.loadSession() ?: return Result.success()
        val client = SupabaseClient()

        val pending = dao.getPendingOutgoingMessages()
        if (pending.isEmpty()) return Result.success()

        var shouldRetry = false
        for (item in pending) {
            if (item.retryCount >= 5) continue
            dao.updateMessageSyncStatus(item.clientMessageId, "SENDING", item.retryCount)
            val result = client.sendMessage(
                accessToken = session.accessToken,
                payload = SendMessagePayload(
                    client_message_id = item.clientMessageId,
                    conversation_id = item.conversationId,
                    body = item.body,
                    reply_to_preview = item.replyToPreview
                )
            )
            when (result) {
                is NetworkResult.Success -> {
                    dao.updateMessageSyncStatus(item.clientMessageId, "SENT", item.retryCount)
                }
                is NetworkResult.ConfigurationRequired,
                is NetworkResult.Unauthorized -> {
                    dao.updateMessageSyncStatus(item.clientMessageId, "FAILED", item.retryCount + 1)
                }
                is NetworkResult.Error -> {
                    dao.updateMessageSyncStatus(item.clientMessageId, "QUEUED", item.retryCount + 1)
                    shouldRetry = true
                }
            }
        }
        return if (shouldRetry) Result.retry() else Result.success()
    }

    companion object {
        private const val WORK_NAME = "pssgmm_offline_sync"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<OfflineSyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}
