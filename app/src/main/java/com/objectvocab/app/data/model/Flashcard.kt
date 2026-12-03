package com.objectvocab.app.data.model

data class Flashcard(
    val flashcardId: String = "",
    val userVocabId: String = "",
    var reviewCount: Int = 0,
    var lastReviewedAt: Long = 0,
    var nextReviewDate: Long = 0,
    var intervalDays: Int = 0,
    var easeFactor: Double = 2.5,
    var lastReviewResult: Int = 0
)
