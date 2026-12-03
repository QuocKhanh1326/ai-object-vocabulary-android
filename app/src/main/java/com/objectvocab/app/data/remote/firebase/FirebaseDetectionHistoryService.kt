package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.DetectionHistory
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseDetectionHistoryService @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val historyCollection = firestore.collection("detection_history")

    suspend fun saveDetectionHistory(history: DetectionHistory) {
        historyCollection.document(history.detectionId).set(history).await()
    }

    suspend fun getUserDetectionHistory(userId: String): List<DetectionHistory> {
        return historyCollection
            .whereEqualTo("userId", userId)
            .orderBy("detectionAt", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(DetectionHistory::class.java)
    }

    suspend fun getDetectionById(detectionId: String): DetectionHistory? {
        return historyCollection
            .document(detectionId)
            .get()
            .await()
            .toObject(DetectionHistory::class.java)
    }

    suspend fun deleteDetectionHistory(detectionId: String) {
        historyCollection.document(detectionId).delete().await()
    }

    suspend fun clearUserHistory(userId: String) {
        val batch = firestore.batch()
        val documents = historyCollection.whereEqualTo("userId", userId).get().await()

        documents.forEach { document ->
            batch.delete(document.reference)
        }

        batch.commit().await()
    }
}
