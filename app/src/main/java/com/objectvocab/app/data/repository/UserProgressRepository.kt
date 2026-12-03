package com.objectvocab.app.data.repository

import com.objectvocab.app.data.model.UserProgress
import com.objectvocab.app.data.remote.firebase.FirebaseUserProgressService
import javax.inject.Inject

class UserProgressRepository @Inject constructor(
    private val userProgressService: FirebaseUserProgressService
) {
    suspend fun createOrUpdateProgress(progress: UserProgress) {
        userProgressService.createOrUpdateProgress(progress)
    }

    suspend fun getUserProgress(userId: String): UserProgress? {
        return userProgressService.getUserProgress(userId)
    }

    suspend fun updateTotalWordsLearned(userId: String, increment: Int) {
        userProgressService.updateTotalWordsLearned(userId, increment)
    }

    suspend fun resetLearningStreak(userId: String) {
        userProgressService.resetLearningStreak(userId)
    }
}
