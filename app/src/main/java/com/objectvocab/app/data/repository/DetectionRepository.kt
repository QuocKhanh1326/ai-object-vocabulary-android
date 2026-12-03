package com.objectvocab.app.data.repository

import com.objectvocab.app.data.model.DetectionHistory
import com.objectvocab.app.data.model.DetectionResult
import com.objectvocab.app.data.remote.firebase.FirebaseDetectionHistoryService
import com.objectvocab.app.data.remote.firebase.FirebaseDetectionResultService
import javax.inject.Inject

class DetectionRepository @Inject constructor(
    private val detectionHistoryService: FirebaseDetectionHistoryService,
    private val detectionResultService: FirebaseDetectionResultService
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

    suspend fun saveDetectionResult(result: DetectionResult) {
        detectionResultService.saveDetectionResult(result)
    }

    suspend fun getDetectionResults(detectionId: String): List<DetectionResult> {
        return detectionResultService.getDetectionResults(detectionId)
    }

    suspend fun deleteDetection(detectionId: String) {
        detectionHistoryService.deleteDetectionHistory(detectionId)
        detectionResultService.deleteDetectionResults(detectionId)
    }

    suspend fun clearUserHistory(userId: String) {
        detectionHistoryService.clearUserHistory(userId)
    }
}
