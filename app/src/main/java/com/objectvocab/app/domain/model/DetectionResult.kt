package com.objectvocab.app.domain.model

data class DetectedObject(
    val label: String,
    val confidence: Float,
    val englishName: String = "",
    val trackingId: Int? = -1
)

data class DetectionResult(
    val imagePath: String,
    val detectedObjects: List<DetectedObject>,
    val timestamp: Long = System.currentTimeMillis()
) {
    val hasObjects: Boolean
        get() = detectedObjects.isNotEmpty()
}
