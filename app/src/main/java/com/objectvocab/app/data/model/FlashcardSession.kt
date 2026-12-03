package com.objectvocab.app.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class FlashcardSession(
    @get:DocumentId
    var documentId: String = "",

    @get:PropertyName("session_id")
    @set:PropertyName("session_id")
    var sessionId: String = "",

    @get:PropertyName("category_id")
    @set:PropertyName("category_id")
    var categoryId: String = "",

    @get:PropertyName("session_number")
    @set:PropertyName("session_number")
    var sessionNumber: Int = 0,

    @get:PropertyName("word_count")
    @set:PropertyName("word_count")
    var wordCount: Int = 20,

    @get:PropertyName("vocab_ids")
    @set:PropertyName("vocab_ids")
    var vocabIds: List<String> = emptyList(),

    @get:PropertyName("created_at")
    @set:PropertyName("created_at")
    var createdAt: Long = System.currentTimeMillis(),

    var status: String = "not_started",
    var learnedCount: Int = 0,
    var progressPercentage: Int = 0
)
