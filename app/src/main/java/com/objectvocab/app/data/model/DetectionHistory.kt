package com.objectvocab.app.data.model

data class DetectionHistory(
    val detectionId: String = "",
    val detectionAt: Long = System.currentTimeMillis(),
    val detectionImgPath: String = "",
    val detectionRecognizedWord: String = "",
    val userId: String = ""
)
