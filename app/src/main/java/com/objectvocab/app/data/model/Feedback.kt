package com.objectvocab.app.data.model

data class Feedback(
    val feedbackId: String = "",
    val feedbackContent: String = "",
    val feedbackRating: Int = 0,
    val feedbackCreatedAt: Long = System.currentTimeMillis(),
    val userId: String = ""
)
