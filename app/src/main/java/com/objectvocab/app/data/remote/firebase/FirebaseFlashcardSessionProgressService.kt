package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.LearningSessionProgress
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseFlashcardSessionProgressService @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    suspend fun getSessionProgress(sessionId: String): LearningSessionProgress? {
        return try {
            val userId = auth.currentUser?.uid ?: return null

            val progressDoc = firestore.collection("LearningSessionProgress")
                .whereEqualTo("sessionId", sessionId)
                .whereEqualTo("userId", userId)
                .get()
                .await()
                .documents
                .firstOrNull()

            progressDoc?.toObject(LearningSessionProgress::class.java)
        } catch (e: Exception) {
            android.util.Log.e("FlashcardSessionProgressService", "Error getting session progress", e)
            null
        }
    }

    suspend fun saveSessionProgress(
        sessionId: String,
        vocabId: String,
        action: String,
        grade: Int,
        durationMs: Long,
        difficulty: String = "normal"
    ): Result<String> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))

            val progressId = firestore.collection("LearningSessionProgress").document().id

            val progress = LearningSessionProgress(
                sessionProgressId = progressId,
                sessionId = sessionId,
                flashcardId = vocabId,
                action = action,
                grade = grade,
                durationMs = durationMs,
                reviewedAt = System.currentTimeMillis(),
                userId = userId,
                difficulty = difficulty
            )

            firestore.collection("LearningSessionProgress")
                .document(progressId)
                .set(progress)
                .await()

            android.util.Log.d("FlashcardSessionProgressService", "Session progress saved: $progressId for vocab: $vocabId in session: $sessionId with difficulty: $difficulty")
            Result.success(progressId)
        } catch (e: Exception) {
            android.util.Log.e("FlashcardSessionProgressService", "Error saving session progress", e)
            Result.failure(e)
        }
    }

    suspend fun getSessionVocabProgressList(sessionId: String): List<LearningSessionProgress> {
        return try {
            val userId = auth.currentUser?.uid ?: return emptyList()

            val progressList = firestore.collection("LearningSessionProgress")
                .whereEqualTo("sessionId", sessionId)
                .whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(LearningSessionProgress::class.java)

            android.util.Log.d("FlashcardSessionProgressService", "Found ${progressList.size} progress records for session: $sessionId")
            progressList
        } catch (e: Exception) {
            android.util.Log.e("FlashcardSessionProgressService", "Error getting vocab progress list", e)
            emptyList()
        }
    }

    suspend fun calculateSessionStats(sessionId: String, totalWordsInSession: Int): Pair<Int, Int> {
        return try {
            val progressList = getSessionVocabProgressList(sessionId)

            val uniqueLearnedVocabIds = progressList
                .filter { it.action == "correct" }
                .map { it.flashcardId }
                .toSet()
            val learnedCount = uniqueLearnedVocabIds.size

            val percentage = if (totalWordsInSession > 0) {
                (learnedCount * 100) / totalWordsInSession
            } else {
                0
            }

            android.util.Log.d("FlashcardSessionProgressService", "Session stats: $learnedCount/$totalWordsInSession unique learned, Progress: $percentage%")
            Pair(learnedCount, percentage)
        } catch (e: Exception) {
            android.util.Log.e("FlashcardSessionProgressService", "Error calculating session stats", e)
            Pair(0, 0)
        }
    }

    suspend fun getAllProgressForSessions(sessionIds: List<String>): List<LearningSessionProgress> {
        return try {
            val userId = auth.currentUser?.uid ?: return emptyList()

            val allProgress = firestore.collection("LearningSessionProgress")
                .whereEqualTo("userId", userId)
                .whereIn("sessionId", sessionIds)
                .get()
                .await()
                .toObjects(LearningSessionProgress::class.java)

            android.util.Log.d("FlashcardSessionProgressService", "Found ${allProgress.size} progress records for ${sessionIds.size} sessions")
            allProgress
        } catch (e: Exception) {
            android.util.Log.e("FlashcardSessionProgressService", "Error getting progress for multiple sessions", e)
            emptyList()
        }
    }

    suspend fun getSessionVocabProgressListWithRetries(baseSessionId: String): List<LearningSessionProgress> {
        return try {
            val userId = auth.currentUser?.uid ?: return emptyList()

            android.util.Log.d("FlashcardSessionProgressService", "Fetching progress for session: $baseSessionId (including retries)")

            val allUserProgress = firestore.collection("LearningSessionProgress")
                .whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(LearningSessionProgress::class.java)

            val retryProgress = allUserProgress.filter {
                it.sessionId.startsWith("$baseSessionId-retry-")
            }

            android.util.Log.d("FlashcardSessionProgressService", "   Found ${retryProgress.size} retry session records")

            if (retryProgress.isNotEmpty()) {

                val latestRetrySessionId = retryProgress
                    .map { it.sessionId }
                    .distinct()
                    .maxByOrNull { sessionId ->

                        sessionId.substringAfterLast("-retry-").toLongOrNull() ?: 0L
                    }

                if (latestRetrySessionId != null) {
                    val latestProgress = retryProgress.filter { it.sessionId == latestRetrySessionId }
                    android.util.Log.d("FlashcardSessionProgressService", "Using latest retry session: $latestRetrySessionId with ${latestProgress.size} records")
                    return latestProgress
                }
            }

            val baseProgress = firestore.collection("LearningSessionProgress")
                .whereEqualTo("sessionId", baseSessionId)
                .whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(LearningSessionProgress::class.java)

            android.util.Log.d("FlashcardSessionProgressService", "Using base session: ${baseProgress.size} records")
            baseProgress
        } catch (e: Exception) {
            android.util.Log.e("FlashcardSessionProgressService", "Error getting vocab progress list with retries: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun calculateSessionStatsWithRetries(baseSessionId: String, totalWordsInSession: Int): Pair<Int, Int> {
        return try {
            val progressList = getSessionVocabProgressListWithRetries(baseSessionId)

            val uniqueLearnedVocabIds = progressList
                .filter { it.action == "correct" }
                .map { it.flashcardId }
                .toSet()
            val learnedCount = uniqueLearnedVocabIds.size

            val percentage = if (totalWordsInSession > 0) {
                (learnedCount * 100) / totalWordsInSession
            } else {
                0
            }

            android.util.Log.d("FlashcardSessionProgressService", "Session stats (with retries): $learnedCount/$totalWordsInSession unique learned, Progress: $percentage%")
            Pair(learnedCount, percentage)
        } catch (e: Exception) {
            android.util.Log.e("FlashcardSessionProgressService", "Error calculating session stats with retries", e)
            Pair(0, 0)
        }
    }
}
