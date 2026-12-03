package com.objectvocab.app.data.model

data class LearningSessionProgress(
    val sessionProgressId: String = "",
    val action: String = "",
    val grade: Int = 0,
    val durationMs: Long = 0,
    val reviewedAt: Long = 0,
    val sessionId: String = "",
    val flashcardId: String = "",
    val userId: String = "",
    val difficulty: String = "normal"
)
