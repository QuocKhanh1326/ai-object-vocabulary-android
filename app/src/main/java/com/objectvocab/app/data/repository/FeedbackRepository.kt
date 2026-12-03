package com.objectvocab.app.data.repository

import com.objectvocab.app.data.model.Feedback
import com.objectvocab.app.data.remote.firebase.FirebaseFeedbackService
import javax.inject.Inject

class FeedbackRepository @Inject constructor(
    private val feedbackService: FirebaseFeedbackService
) {
    suspend fun submitFeedback(feedback: Feedback) {
        feedbackService.submitFeedback(feedback)
    }

    suspend fun getUserFeedback(userId: String): List<Feedback> {
        return feedbackService.getUserFeedback(userId)
    }

    suspend fun getAllFeedback(): List<Feedback> {
        return feedbackService.getAllFeedback()
    }

    suspend fun deleteFeedback(feedbackId: String) {
        feedbackService.deleteFeedback(feedbackId)
    }
}
