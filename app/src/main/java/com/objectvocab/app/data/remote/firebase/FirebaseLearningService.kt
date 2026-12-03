package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.LearningSession
import com.objectvocab.app.data.model.LearningSessionProgress
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseLearningService @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val sessionCollection = firestore.collection("learning_sessions")
    private val progressCollection = firestore.collection("learning_session_progress")

    suspend fun createLearningSession(session: LearningSession) {
        sessionCollection.document(session.sessionId).set(session).await()
    }

    suspend fun getLearningSession(sessionId: String): LearningSession? {
        return sessionCollection.document(sessionId).get().await()
            .toObject(LearningSession::class.java)
    }

    suspend fun getUserLearningSessions(userId: String): List<LearningSession> {
        return sessionCollection
            .whereEqualTo("userId", userId)
            .orderBy("startTime", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(LearningSession::class.java)
    }

    suspend fun updateLearningSession(session: LearningSession) {
        sessionCollection.document(session.sessionId).set(session).await()
    }

    suspend fun saveLearningProgress(progress: LearningSessionProgress) {
        progressCollection.document(progress.sessionProgressId).set(progress).await()
    }

    suspend fun getSessionProgress(sessionId: String): List<LearningSessionProgress> {
        return progressCollection
            .whereEqualTo("sessionId", sessionId)
            .orderBy("reviewedAt", Query.Direction.ASCENDING)
            .get()
            .await()
            .toObjects(LearningSessionProgress::class.java)
    }

    suspend fun deleteSession(sessionId: String) {

        val batch = firestore.batch()

        batch.delete(sessionCollection.document(sessionId))

        val progressDocs = progressCollection
            .whereEqualTo("sessionId", sessionId)
            .get()
            .await()

        progressDocs.forEach { doc ->
            batch.delete(doc.reference)
        }

        batch.commit().await()
    }

    suspend fun getIncompleteSessionByCategory(userId: String, categoryId: String): LearningSession? {
        return try {
            val result = sessionCollection
                .whereEqualTo("userId", userId)
                .whereEqualTo("categoryId", categoryId)
                .whereEqualTo("endTime", 0L)
                .get()
                .await()

            if (result.documents.isNotEmpty()) {
                android.util.Log.d("FirebaseLearningService", "Found incomplete session for user: ${result.documents.first().id}")
                result.documents.first().toObject(LearningSession::class.java)
            } else {
                android.util.Log.d("FirebaseLearningService", "No incomplete session found for user $userId in category $categoryId")
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseLearningService", "Error getting incomplete session: ${e.message}", e)
            null
        }
    }

    suspend fun finishLearningSession(sessionId: String): Boolean {
        return try {

            val sessionDoc = sessionCollection.document(sessionId).get().await()
            val startTime = sessionDoc.getLong("startTime") ?: System.currentTimeMillis()

            val currentTime = System.currentTimeMillis()
            val sessionDuration = currentTime - startTime

            android.util.Log.d("FirebaseLearningService", "   Session duration calculation:")
            android.util.Log.d("FirebaseLearningService", "   Start time: $startTime")
            android.util.Log.d("FirebaseLearningService", "   End time: $currentTime")
            android.util.Log.d("FirebaseLearningService", "   Duration: $sessionDuration ms (${sessionDuration / 1000} seconds)")

            sessionCollection.document(sessionId)
                .update(mapOf(
                    "endTime" to currentTime,
                    "sessionDuration" to sessionDuration
                ))
                .await()

            android.util.Log.d("FirebaseLearningService", "Learning session finished: $sessionId (duration: ${sessionDuration / 1000}s)")
            true
        } catch (e: Exception) {
            android.util.Log.e("FirebaseLearningService", "Error finishing session: ${e.message}", e)
            false
        }
    }

    suspend fun incrementWordsReviewed(sessionId: String): Boolean {
        return try {

            sessionCollection.document(sessionId)
                .update("wordsReviewed", com.google.firebase.firestore.FieldValue.increment(1))
                .await()

            android.util.Log.d("FirebaseLearningService", "Incremented wordsReviewed for session: $sessionId")
            true
        } catch (e: Exception) {
            android.util.Log.e("FirebaseLearningService", "Error incrementing wordsReviewed: ${e.message}", e)
            false
        }
    }
}
