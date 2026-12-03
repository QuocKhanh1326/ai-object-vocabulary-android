package com.objectvocab.app.data.model

data class SrsCard(
    val cardId: String = "",
    val userId: String = "",
    val vocabId: String = "",
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Double = 2.5,
    val lastDifficulty: String = "",
    val lastReviewedAt: Long = 0L,
    val nextReviewAt: Long = 0L
)
