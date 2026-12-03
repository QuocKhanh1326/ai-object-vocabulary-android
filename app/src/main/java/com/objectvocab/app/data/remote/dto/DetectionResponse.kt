package com.objectvocab.app.data.remote.dto

data class DetectionResponse(
    val label: String,
    val confidence: Float,
    val boundingBox: BoundingBox,
    val detectionId: String,
    val timestamp: Long
)

data class DetectionHistoryResponse(
    val detectionId: String,
    val imageUrl: String,
    val detectedObjects: List<String>,
    val timestamp: Long
)

data class BoundingBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)
