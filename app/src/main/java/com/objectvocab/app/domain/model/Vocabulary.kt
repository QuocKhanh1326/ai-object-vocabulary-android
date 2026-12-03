package com.objectvocab.app.domain.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class Vocabulary(
    @DocumentId
    val vocab_id: String = "",

    @PropertyName("vocab_word_en")
    val englishName: String = "",

    @PropertyName("vocab_vi")
    val vietnameseName: String = "",

    @PropertyName("vocab_ipa")
    val pronunciation: String = "",

    @PropertyName("vocab_audio_url")
    val audioUrl: String = "",

    @PropertyName("vocab_part_of_speech")
    val partOfSpeech: String = "",

    @PropertyName("vocab_created_at")
    val createdAt: Long = System.currentTimeMillis(),

    val userId: String = "",
    val imageUrl: String = "",
    val category: String = "",
    val confidence: Float = 0f,
    val isLearned: Boolean = false,
    val learningCount: Int = 0,
    val correctCount: Int = 0,
    val detectedAt: Long = System.currentTimeMillis(),
    val source: String = "DETECTION"
) {

    val id: String get() = vocab_id
}
