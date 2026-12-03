package com.objectvocab.app.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.objectvocab.app.data.model.DetectionHistory
import com.objectvocab.app.data.repository.DetectionHistoryRepository
import com.objectvocab.app.data.repository.DetectionRepository
import com.objectvocab.app.data.repository.VocabularyRepository
import com.objectvocab.app.domain.model.DetectedObject
import com.objectvocab.app.domain.model.DetectionResult
import com.objectvocab.app.domain.model.Vocabulary
import com.objectvocab.app.utils.BoundingBoxDrawer
import com.objectvocab.app.utils.ImageUtils
import com.objectvocab.app.utils.YOLOv8ObjectDetector
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class DetectionUiState(
    val detectionResult: DetectionResult? = null,
    val imageWithBoundingBoxes: Bitmap? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val saveSuccess: Boolean = false,
    val pendingNavigateToResult: Boolean = false
)

@HiltViewModel
class DetectionViewModel @Inject constructor(
    private val vocabularyRepository: VocabularyRepository,
    private val detectionHistoryRepository: DetectionHistoryRepository,
    private val detectionRepository: DetectionRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetectionUiState())
    val uiState: StateFlow<DetectionUiState> = _uiState.asStateFlow()

    companion object {
        private const val TAG = "DetectionViewModel"
    }

    private var objectDetector: YOLOv8ObjectDetector? = null
    private var detectorInitJob: Job? = null
    private var appContext: Context? = null

    fun initializeDetector(context: Context) {
        if (objectDetector != null || detectorInitJob?.isActive == true) return
        appContext = context.applicationContext
        detectorInitJob = viewModelScope.launch(Dispatchers.Default) {
            try {
                Log.d(TAG, "Initializing YOLOv8 detector (yolov8m-oiv7.tflite)...")
                objectDetector = YOLOv8ObjectDetector(
                    context = context.applicationContext,
                    modelPath = "yolov8m-oiv7.tflite",
                    labelsPath = "labels.txt",
                    confidenceThreshold = 0.55f,
                    maxResults = 10
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize detector", e)
                _uiState.update { it.copy(errorMessage = "Lỗi khởi tạo detector: ${e.message}") }
            }
        }
    }

    private fun scaleBitmap(bitmap: Bitmap, maxDimension: Int = 1080): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap

        val scaleFactor = if (width > height) {
            maxDimension.toFloat() / width
        } else {
            maxDimension.toFloat() / height
        }
        val newWidth = (width * scaleFactor).toInt()
        val newHeight = (height * scaleFactor).toInt()
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    fun detectObjects(bitmap: Bitmap, imagePath: String) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                detectorInitJob?.join()
                val detector = objectDetector
                if (detector == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Detector chưa được khởi tạo") }
                    return@launch
                }

                val savedImagePath = if (imagePath.startsWith("content://")) {
                    withContext(Dispatchers.IO) {
                        appContext?.let { ctx ->
                            ImageUtils.copyImageToInternalStorage(ctx, Uri.parse(imagePath))
                        } ?: imagePath
                    }
                } else {
                    imagePath
                }

                val scaledBitmap = withContext(Dispatchers.Default) {
                    scaleBitmap(bitmap)
                }

                val detections = withContext(Dispatchers.Default) {
                    detector.detect(scaledBitmap)
                }

                val bitmapWithBoxes = if (detections.isNotEmpty()) {
                    withContext(Dispatchers.Default) {
                        BoundingBoxDrawer.drawBoundingBoxes(scaledBitmap, detections)
                    }
                } else {
                    scaledBitmap
                }

                val detectedObjectsList = mutableListOf<DetectedObject>()
                var lowConfidenceDetections = 0

                detections.forEach { detection ->
                    val labels = detection.labels
                    if (labels.isNotEmpty()) {
                        val label = labels[0]
                        if (label.confidence > 0.35f) {
                            val customLabel = YOLOv8ObjectDetector.getLabel(label.index)
                                ?: "Unknown (index: ${label.index})"
                            detectedObjectsList.add(
                                DetectedObject(
                                    label = customLabel,
                                    confidence = label.confidence,
                                    englishName = customLabel,
                                    trackingId = detection.trackingId
                                )
                            )
                        } else {
                            lowConfidenceDetections++
                        }
                    }
                }

                val result = DetectionResult(
                    imagePath = savedImagePath,
                    detectedObjects = detectedObjectsList,
                    timestamp = System.currentTimeMillis()
                )

                val errorMsg = when {
                    detectedObjectsList.isNotEmpty() -> {

                        viewModelScope.launch(Dispatchers.IO) {
                            saveDetectionHistoryAutomatic(savedImagePath, detectedObjectsList)
                        }
                        null
                    }
                    lowConfidenceDetections > 0 ->
                        "Không thể nhận diện vật thể. Vui lòng thử với hình ảnh rõ nét hơn"
                    else ->
                        "Không tìm thấy vật thể nào trong ảnh"
                }

                viewModelScope.launch(Dispatchers.IO) {
                    appContext?.let { ImageUtils.cleanupOldImages(it) }
                }

                _uiState.update {
                    it.copy(
                        detectionResult = result,
                        imageWithBoundingBoxes = bitmapWithBoxes,
                        isLoading = false,
                        errorMessage = errorMsg,
                        pendingNavigateToResult = true
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Detection error", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Lỗi: ${e.message}"
                    )
                }
            }
        }
    }

    private suspend fun saveDetectionHistoryAutomatic(
        imagePath: String,
        detectedObjects: List<DetectedObject>
    ) {
        try {
            val userId = auth.currentUser?.uid
            if (userId.isNullOrEmpty() || detectedObjects.isEmpty()) return

            val recognizedWords = detectedObjects.joinToString(", ") { it.englishName }
            val detectionId = "detection_${userId}_${System.currentTimeMillis()}"

            val history = DetectionHistory(
                detectionId = detectionId,
                detectionAt = System.currentTimeMillis(),
                detectionImgPath = imagePath,
                detectionRecognizedWord = recognizedWords,
                userId = userId
            )
            detectionHistoryRepository.saveDetectionHistory(history)

            detectedObjects.forEachIndexed { index, detectedObj ->
                val resultId = "${detectionId}_result_$index"
                val dataResult = com.objectvocab.app.data.model.DetectionResult(
                    resultId = resultId,
                    detectionConfidenceScore = detectedObj.confidence,
                    detectionId = detectionId,
                    vocabId = detectedObj.englishName.lowercase().replace(" ", "_")
                )
                detectionRepository.saveDetectionResult(dataResult)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save detection history", e)
        }
    }

    fun saveDetectedObjectsToVocabulary(detectedObjects: List<DetectedObject>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val vocabularyList = detectedObjects.map { obj ->
                    Vocabulary(
                        englishName = obj.englishName,
                        vietnameseName = obj.label,
                        confidence = obj.confidence,
                        source = "DETECTION"
                    )
                }
                vocabularyRepository.saveMultipleVocabulary(vocabularyList)
                    .onSuccess { count ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                saveSuccess = true,
                                errorMessage = "Đã lưu $count từ vựng"
                            )
                        }
                    }
                    .onFailure { ex ->
                        _uiState.update {
                            it.copy(isLoading = false, errorMessage = ex.message ?: "Lỗi lưu")
                        }
                    }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.message ?: "Lỗi lưu")
                }
            }
        }
    }

    fun consumeNavigateToResult() {
        _uiState.update { it.copy(pendingNavigateToResult = false) }
    }

    fun clearResult() {
        _uiState.update {
            it.copy(
                detectionResult = null,
                imageWithBoundingBoxes = null,
                errorMessage = null,
                saveSuccess = false,
                pendingNavigateToResult = false
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            objectDetector?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing detector", e)
        }
    }
}
