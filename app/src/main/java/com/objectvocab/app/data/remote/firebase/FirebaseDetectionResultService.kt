package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.DetectionResult
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseDetectionResultService @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val resultCollection = firestore.collection("detection_results")

    suspend fun saveDetectionResult(result: DetectionResult) {
        resultCollection.document(result.resultId).set(result).await()
    }

    suspend fun getDetectionResults(detectionId: String): List<DetectionResult> {
        return resultCollection
            .whereEqualTo("detectionId", detectionId)
            .orderBy("detectionConfidenceScore", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(DetectionResult::class.java)
    }

    suspend fun deleteDetectionResults(detectionId: String) {
        val batch = firestore.batch()
        val documents = resultCollection
            .whereEqualTo("detectionId", detectionId)
            .get()
            .await()

        documents.forEach { document ->
            batch.delete(document.reference)
        }

        batch.commit().await()
    }
}
