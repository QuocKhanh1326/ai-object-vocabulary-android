package com.objectvocab.app.data.model

data class UserProgress(
    val progressId: String = "",
    val totalWordsLearned: Int = 0,
    val totalTimeSpent: Long = 0,
    val totalSessions: Int = 0,
    val lastActiveDay: Long = 0,
    val progressCreatedAt: Long = System.currentTimeMillis(),
    val userId: String = ""
)
