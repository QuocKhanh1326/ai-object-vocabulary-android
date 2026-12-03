package com.objectvocab.app.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.objectvocab.app.data.repository.VocabularyRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import javax.inject.Inject

data class DayStudyCount(
    val dayLabel: String,
    val count: Int
)

data class ProgressUiState(
    val vocabCount: Int = 0,
    val sessionsCount: Int = 0,
    val totalStudyTimeSeconds: Int = 0,
    val wordsReviewedToday: Int = 0,
    val last7Days: List<DayStudyCount> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val vocabularyRepository: VocabularyRepository,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(ProgressUiState())
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    companion object {
        private const val PREFS_NAME = "user_prefs"
        private const val KEY_VOCABULARY_COUNT = "vocabulary_count"
        private const val KEY_TOTAL_STUDY_TIME = "total_study_time"
        private const val KEY_SESSIONS_COUNT = "sessions_count"
        private const val TAG = "ProgressViewModel"
    }

    init {
        loadFromCache()
        loadProgressData(forceRefresh = false)
    }

    private fun loadFromCache() {
        _uiState.update {
            it.copy(
                vocabCount = prefs.getInt(KEY_VOCABULARY_COUNT, 0),
                totalStudyTimeSeconds = prefs.getInt(KEY_TOTAL_STUDY_TIME, 0),
                sessionsCount = prefs.getInt(KEY_SESSIONS_COUNT, 0),
                last7Days = buildLast7DaysList(emptyMap())
            )
        }
    }

    fun loadProgressData(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val userId = auth.currentUser?.uid
                if (userId == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Vui lòng đăng nhập lại") }
                    return@launch
                }

                val vocabResult = vocabularyRepository.getUserPersonalVocabulary(forceRefresh = forceRefresh)
                val vocabCount = if (vocabResult.isSuccess) {
                    vocabResult.getOrNull()?.size ?: 0
                } else 0

                var sessionsCount = 0
                var totalStudyTime = 0
                try {
                    val sessionsSnapshot = firestore.collection("learning_sessions")
                        .whereEqualTo("userId", userId)
                        .get()
                        .await()

                    val completedSessions = sessionsSnapshot.documents.filter { doc ->
                        (doc.getLong("endTime") ?: 0L) > 0L
                    }
                    completedSessions.forEach { doc ->
                        sessionsCount++
                        val duration = doc.getLong("sessionDuration") ?: run {
                            val endTime = doc.getLong("endTime") ?: 0L
                            val startTime = doc.getLong("startTime") ?: 0L
                            if (endTime > startTime) endTime - startTime else 0L
                        }
                        totalStudyTime += (duration / 1000).toInt()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading learning_sessions", e)
                }

                var wordsReviewedToday = 0
                val last7DaysMap = mutableMapOf<String, Int>()
                try {
                    val todayStart = getTodayStartTime()
                    val sevenDaysAgo = todayStart - (7L * 24 * 60 * 60 * 1000)
                    val collectionNames = listOf("learning_session_progress", "LearningSessionProgress")
                    var progressSnapshot: QuerySnapshot? = null

                    for (collectionName in collectionNames) {
                        try {
                            val snapshot = firestore.collection(collectionName)
                                .whereEqualTo("userId", userId)
                                .get()
                                .await()
                            if (snapshot.size() > 0) {
                                progressSnapshot = snapshot
                                break
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error checking $collectionName", e)
                        }
                    }

                    progressSnapshot?.documents?.forEach { doc ->
                        val reviewedAt = doc.getLong("reviewedAt") ?: 0L
                        if (reviewedAt >= todayStart) {
                            wordsReviewedToday++
                        }
                        if (reviewedAt >= sevenDaysAgo) {
                            val key = getDateKey(reviewedAt)
                            last7DaysMap[key] = (last7DaysMap[key] ?: 0) + 1
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading progress records", e)
                }

                prefs.edit().apply {
                    putInt(KEY_VOCABULARY_COUNT, vocabCount)
                    putInt(KEY_TOTAL_STUDY_TIME, totalStudyTime)
                    putInt(KEY_SESSIONS_COUNT, sessionsCount)
                    apply()
                }

                _uiState.update {
                    it.copy(
                        vocabCount = vocabCount,
                        sessionsCount = sessionsCount,
                        totalStudyTimeSeconds = totalStudyTime,
                        wordsReviewedToday = wordsReviewedToday,
                        last7Days = buildLast7DaysList(last7DaysMap),
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading progress data", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Lỗi tải dữ liệu: ${e.message}"
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun getDateKey(timestamp: Long): String {
        val calendar = Calendar.getInstance().apply { timeInMillis = timestamp }
        return "${calendar.get(Calendar.YEAR)}-${calendar.get(Calendar.MONTH) + 1}-${calendar.get(Calendar.DAY_OF_MONTH)}"
    }

    private fun getTodayStartTime(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun buildLast7DaysList(data: Map<String, Int>): List<DayStudyCount> {
        val calendar = Calendar.getInstance()
        val days = mutableListOf<DayStudyCount>()
        for (i in 6 downTo 0) {
            calendar.timeInMillis = System.currentTimeMillis()
            calendar.add(Calendar.DAY_OF_YEAR, -i)
            val dateKey = getDateKey(calendar.timeInMillis)
            val count = data[dateKey] ?: 0
            val label = when (calendar.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "CN"
                Calendar.MONDAY -> "T2"
                Calendar.TUESDAY -> "T3"
                Calendar.WEDNESDAY -> "T4"
                Calendar.THURSDAY -> "T5"
                Calendar.FRIDAY -> "T6"
                Calendar.SATURDAY -> "T7"
                else -> ""
            }
            days.add(DayStudyCount(dayLabel = label, count = count))
        }
        return days
    }
}
