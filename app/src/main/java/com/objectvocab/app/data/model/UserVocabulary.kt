package com.objectvocab.app.data.model

data class UserVocabulary(
    val userVocabId: String = "",
    val userVocabStatus: String = "",
    val addedDate: Long = System.currentTimeMillis(),
    val lastReviewedAt: Long = 0,
    val userId: String = "",
    val vocabId: String = ""
)
