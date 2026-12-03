package com.objectvocab.app.data.model

data class LearningSession(
    val sessionId: String = "",
    val startTime: Long = 0,
    val endTime: Long = 0,
    val sessionType: String = "",
    val wordsReviewed: Int = 0,
    val sessionDuration: Long = 0,
    val userId: String = "",
    val categoryId: String = ""
)
