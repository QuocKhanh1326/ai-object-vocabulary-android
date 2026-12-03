package com.objectvocab.app.data.model

data class DetectionResult(
    val resultId: String = "",
    val detectionConfidenceScore: Float = 0f,
    val detectionId: String = "",
    val vocabId: String = ""
)
