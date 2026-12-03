package com.objectvocab.app.utils

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class SrsReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()
            val now = System.currentTimeMillis()
            val snapshot = FirebaseFirestore.getInstance()
                .collection("user_srs_cards")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            val dueCount = snapshot.documents.count { doc ->
                val nextReviewAt = doc.getLong("nextReviewAt") ?: 0L
                nextReviewAt in 1..now
            }

            if (dueCount > 0) {
                SrsReminderManager.showReminderNotification(
                    context = applicationContext,
                    dueCount = dueCount
                )
            }
            Log.d("SrsReminderWorker", "Checked SRS due cards for $userId: dueCount=$dueCount")
            Result.success()
        } catch (e: Exception) {
            Log.e("SrsReminderWorker", "Reminder worker failed", e)
            Result.retry()
        }
    }
}
