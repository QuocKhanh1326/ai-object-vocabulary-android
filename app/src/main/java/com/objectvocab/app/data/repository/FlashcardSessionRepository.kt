package com.objectvocab.app.data.repository

import com.objectvocab.app.data.model.LearningSessionProgress
import com.objectvocab.app.data.remote.firebase.FirebaseFlashcardSessionProgressService
import javax.inject.Inject

class FlashcardSessionRepository @Inject constructor(
    private val sessionProgressService: FirebaseFlashcardSessionProgressService
) {

    suspend fun getSessionProgress(sessionId: String): LearningSessionProgress? {
        return sessionProgressService.getSessionProgress(sessionId)
    }

    suspend fun saveSessionProgress(
        sessionId: String,
        vocabId: String,
        action: String,
        grade: Int,
        durationMs: Long,
        difficulty: String = "normal"
    ): Result<String> {
        return sessionProgressService.saveSessionProgress(sessionId, vocabId, action, grade, durationMs, difficulty)
    }

    suspend fun getSessionVocabProgressList(sessionId: String): List<LearningSessionProgress> {
        return sessionProgressService.getSessionVocabProgressList(sessionId)
    }

    suspend fun calculateSessionStats(sessionId: String, totalWordsInSession: Int): Pair<Int, Int> {
        return try {
            android.util.Log.d("FlashcardSessionRepository", "Calculating stats for session: $sessionId (total: $totalWordsInSession words)")

            val progressList = sessionProgressService.getSessionVocabProgressListWithRetries(sessionId)

            android.util.Log.d("FlashcardSessionRepository", "Found ${progressList.size} progress records")

            val uniqueLearnedVocabIds = progressList
                .filter { it.action == "correct" }
                .map { it.flashcardId }
                .toSet()
            val learnedCount = uniqueLearnedVocabIds.size

            val progressPercentage = if (totalWordsInSession > 0) {
                (learnedCount * 100) / totalWordsInSession
            } else {
                0
            }

            android.util.Log.d("FlashcardSessionRepository", "Stats: $learnedCount/$totalWordsInSession unique learned (${progressPercentage}%)")
            Pair(learnedCount, progressPercentage)
        } catch (e: Exception) {
            android.util.Log.e("FlashcardSessionRepository", "Error calculating session stats: ${e.message}", e)
            Pair(0, 0)
        }
    }

    suspend fun getProgressForMultipleSessions(
        sessionIds: List<String>,
        totalWords: Int
    ): List<Pair<Int, Int>> {
        return try {
            android.util.Log.d("FlashcardSessionRepository", "Fetching progress for ${sessionIds.size} sessions at once...")

            val allProgress = sessionProgressService.getAllProgressForSessions(sessionIds)

            val results = sessionIds.map { sessionId ->

                val progressList = sessionProgressService.getSessionVocabProgressListWithRetries(sessionId)

                val uniqueLearnedVocabIds = progressList
                    .filter { it.action == "correct" }
                    .map { it.flashcardId }
                    .toSet()
                val learnedCount = uniqueLearnedVocabIds.size

                val wordsPerSession = 20
                val progressPercentage = if (wordsPerSession > 0) {
                    (learnedCount * 100) / wordsPerSession
                } else {
                    0
                }

                android.util.Log.d("FlashcardSessionRepository", "Session $sessionId: $learnedCount/$wordsPerSession unique learned (${progressPercentage}%)")
                Pair(learnedCount, progressPercentage)
            }

            android.util.Log.d("FlashcardSessionRepository", "Fetched progress for all sessions")
            results
        } catch (e: Exception) {
            android.util.Log.e("FlashcardSessionRepository", "Error fetching progress for multiple sessions", e)

            sessionIds.map { Pair(0, 0) }
        }
    }

    suspend fun isVocabAlreadyRatedInSession(sessionId: String, vocabId: String): Result<Boolean> {
        return try {
            android.util.Log.d("FlashcardSessionRepository", "Checking if vocab $vocabId already rated in session $sessionId")

            val progressList = sessionProgressService.getSessionVocabProgressList(sessionId)
            val alreadyRated = progressList.any { it.flashcardId == vocabId }

            android.util.Log.d("FlashcardSessionRepository", "Vocab $vocabId already rated: $alreadyRated")
            Result.success(alreadyRated)
        } catch (e: Exception) {
            android.util.Log.e("FlashcardSessionRepository", "Error checking if vocab already rated: ${e.message}", e)
            Result.failure(e)
        }
    }
}
