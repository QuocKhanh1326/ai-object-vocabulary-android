package com.objectvocab.app.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.objectvocab.app.data.repository.SrsOverview
import com.objectvocab.app.data.repository.SrsRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

data class RecentDetectionItem(
    val detectionId: String,
    val displayWords: String,
    val moreCount: String,
    val timestamp: Long
)

data class DetectionHistoryNavigationData(
    val detectionId: String,
    val recognizedWords: String,
    val detectionAt: Long,
    val imageUrl: String
)

data class MainUiState(
    val userName: String = "Người dùng",
    val recentDetections: List<RecentDetectionItem> = emptyList(),
    val isLoadingRecent: Boolean = false,
    val srsOverview: SrsOverview = SrsOverview(),
    val errorMessage: String? = null,
    val selectedHistoryDetail: DetectionHistoryNavigationData? = null
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val srsRepository: SrsRepository,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    companion object {
        private const val PREFS_NAME = "user_prefs"
        private const val KEY_USER_NAME = "user_name"
        private const val TAG = "MainViewModel"
    }

    init {
        refresh()
    }

    fun refresh() {
        loadUserData()
        loadRecentDetections()
        refreshSrsOverview(forceRefresh = true)
    }

    fun refreshSrsOverview(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            try {
                val overview = srsRepository.getSrsOverview(forceRefresh = forceRefresh)
                _uiState.update { it.copy(srsOverview = overview) }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading SRS overview", e)
            }
        }
    }

    private fun loadUserData() {
        val userId = auth.currentUser?.uid ?: return
        val cachedName = prefs.getString(KEY_USER_NAME, null)
        if (!cachedName.isNullOrBlank()) {
            _uiState.update { it.copy(userName = cachedName) }
            return
        }

        viewModelScope.launch {
            try {
                val doc = firestore.collection("users").document(userId).get().await()
                val name = doc.getString("userName")?.takeIf { it.isNotBlank() } ?: "Người dùng"
                prefs.edit().putString(KEY_USER_NAME, name).apply()
                _uiState.update { it.copy(userName = name) }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading user data", e)
            }
        }
    }

    fun loadRecentDetections() {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRecent = true, errorMessage = null) }
            try {
                val documents = firestore.collection("detection_history")
                    .whereEqualTo("userId", userId)
                    .limit(20)
                    .get()
                    .await()

                val items = documents.documents
                    .sortedByDescending { it.getLong("detectionAt") ?: 0L }
                    .take(5)
                    .map { doc ->
                        val recognizedWords = doc.getString("detectionRecognizedWord") ?: ""
                        val words = recognizedWords.split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        val displayWords = words.take(3).joinToString(", ")
                        val moreCount = if (words.size > 3) "+${words.size - 3}" else ""
                        RecentDetectionItem(
                            detectionId = doc.getString("detectionId") ?: doc.id,
                            displayWords = displayWords.ifEmpty { "Vật thể đã nhận diện" },
                            moreCount = moreCount,
                            timestamp = doc.getLong("detectionAt") ?: 0L
                        )
                    }

                _uiState.update {
                    it.copy(
                        recentDetections = items,
                        isLoadingRecent = false
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading recent detections", e)
                _uiState.update {
                    it.copy(
                        isLoadingRecent = false,
                        errorMessage = "Lỗi tải lịch sử nhận diện"
                    )
                }
            }
        }
    }

    fun openDetectionHistory(detectionId: String) {
        if (auth.currentUser?.uid == null) {
            _uiState.update { it.copy(errorMessage = "Vui lòng đăng nhập") }
            return
        }
        viewModelScope.launch {
            try {
                val doc = firestore.collection("detection_history")
                    .document(detectionId)
                    .get()
                    .await()

                if (doc.exists()) {
                    _uiState.update {
                        it.copy(
                            selectedHistoryDetail = DetectionHistoryNavigationData(
                                detectionId = detectionId,
                                recognizedWords = doc.getString("detectionRecognizedWord") ?: "",
                                detectionAt = doc.getLong("detectionAt") ?: 0L,
                                imageUrl = doc.getString("detectionImgPath") ?: ""
                            )
                        )
                    }
                } else {
                    _uiState.update { it.copy(errorMessage = "Không tìm thấy dữ liệu nhận diện") }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading detection history detail", e)
                _uiState.update { it.copy(errorMessage = "Lỗi tải chi tiết nhận diện") }
            }
        }
    }

    fun consumeHistoryNavigation() {
        _uiState.update { it.copy(selectedHistoryDetail = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
