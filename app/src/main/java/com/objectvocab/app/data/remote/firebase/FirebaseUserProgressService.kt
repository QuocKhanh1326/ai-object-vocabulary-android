package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.UserProgress
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseUserProgressService @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val progressCollection = firestore.collection("user_progress")

    suspend fun createOrUpdateProgress(progress: UserProgress) {
        progressCollection.document(progress.userId).set(progress).await()
    }

    suspend fun getUserProgress(userId: String): UserProgress? {
        return progressCollection
            .document(userId)
            .get()
            .await()
            .toObject(UserProgress::class.java)
    }

    suspend fun updateTotalWordsLearned(userId: String, increment: Int) {
        val progressRef = progressCollection.document(userId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(progressRef)
            val currentProgress = snapshot.toObject(UserProgress::class.java)
            if (currentProgress != null) {
                val newTotal = currentProgress.totalWordsLearned + increment
                transaction.update(progressRef, "totalWordsLearned", newTotal)
            }
        }.await()
    }

    suspend fun resetLearningStreak(userId: String) {
        progressCollection.document(userId)
            .update("learningStreak", 0)
            .await()
    }
}
