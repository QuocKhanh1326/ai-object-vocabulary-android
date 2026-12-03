package com.objectvocab.app.data.repository

import com.objectvocab.app.data.model.DetectionHistory
import com.objectvocab.app.data.remote.firebase.FirebaseDetectionHistoryService
import javax.inject.Inject

class DetectionHistoryRepository @Inject constructor(
    private val detectionHistoryService: FirebaseDetectionHistoryService
) {
    suspend fun saveDetectionHistory(history: DetectionHistory) {
        detectionHistoryService.saveDetectionHistory(history)
    }

    suspend fun getUserDetectionHistory(userId: String): List<DetectionHistory> {
        return detectionHistoryService.getUserDetectionHistory(userId)
    }

    suspend fun getDetectionById(detectionId: String): DetectionHistory? {
        return detectionHistoryService.getDetectionById(detectionId)
    }

    suspend fun deleteDetectionHistory(detectionId: String) {
        detectionHistoryService.deleteDetectionHistory(detectionId)
    }

    suspend fun clearUserHistory(userId: String) {
        detectionHistoryService.clearUserHistory(userId)
    }
}
