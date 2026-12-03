package com.objectvocab.app.data.repository

import com.objectvocab.app.data.model.LearningSession
import com.objectvocab.app.data.model.LearningSessionProgress
import com.objectvocab.app.data.remote.firebase.FirebaseLearningService
import javax.inject.Inject

class LearningRepository @Inject constructor(
    private val learningService: FirebaseLearningService
) {
    suspend fun createLearningSession(session: LearningSession) {
        learningService.createLearningSession(session)
    }

    suspend fun getLearningSession(sessionId: String): LearningSession? {
        return learningService.getLearningSession(sessionId)
    }

    suspend fun getUserLearningSessions(userId: String): List<LearningSession> {
        return learningService.getUserLearningSessions(userId)
    }

    suspend fun updateLearningSession(session: LearningSession) {
        learningService.updateLearningSession(session)
    }

    suspend fun saveLearningProgress(progress: LearningSessionProgress) {
        learningService.saveLearningProgress(progress)
    }

    suspend fun getSessionProgress(sessionId: String): List<LearningSessionProgress> {
        return learningService.getSessionProgress(sessionId)
    }

    suspend fun deleteSession(sessionId: String) {
        learningService.deleteSession(sessionId)
    }

    suspend fun getIncompleteSessionByCategory(userId: String, categoryId: String): LearningSession? {
        return learningService.getIncompleteSessionByCategory(userId, categoryId)
    }

    suspend fun finishLearningSession(sessionId: String): Boolean {
        return learningService.finishLearningSession(sessionId)
    }

    suspend fun incrementWordsReviewed(sessionId: String): Boolean {
        return learningService.incrementWordsReviewed(sessionId)
    }

    suspend fun isSessionCompleted(sessionId: String): Boolean {
        return try {
            val session = learningService.getLearningSession(sessionId)
            session != null && session.endTime > 0
        } catch (e: Exception) {

            false
        }
    }
}
