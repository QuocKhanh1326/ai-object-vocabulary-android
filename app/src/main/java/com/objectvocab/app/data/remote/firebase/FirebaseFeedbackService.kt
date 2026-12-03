package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.Feedback
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseFeedbackService @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val feedbackCollection = firestore.collection("feedback")

    suspend fun submitFeedback(feedback: Feedback) {
        feedbackCollection.document(feedback.feedbackId).set(feedback).await()
    }

    suspend fun getUserFeedback(userId: String): List<Feedback> {
        return feedbackCollection
            .whereEqualTo("userId", userId)
            .orderBy("feedbackCreatedAt", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(Feedback::class.java)
    }

    suspend fun getAllFeedback(): List<Feedback> {
        return feedbackCollection
            .orderBy("feedbackCreatedAt", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(Feedback::class.java)
    }

    suspend fun deleteFeedback(feedbackId: String) {
        feedbackCollection.document(feedbackId).delete().await()
    }
}
