package com.objectvocab.app.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.objectvocab.app.data.model.Category
import com.objectvocab.app.data.model.FlashcardSession
import com.objectvocab.app.data.repository.CategoryRepository
import com.objectvocab.app.data.repository.FlashcardSessionRepository
import com.objectvocab.app.data.repository.VocabularyRepository
import com.objectvocab.app.domain.model.Vocabulary
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

data class CategoryWordCountItem(
    val category: Category,
    val wordCount: Int
)

data class FlashcardUiState(
    val categories: List<CategoryWordCountItem> = emptyList(),
    val isLoadingCategories: Boolean = false,
    val sessions: List<FlashcardSession> = emptyList(),
    val isLoadingSessions: Boolean = false,
    val personalSessions: List<FlashcardSession> = emptyList(),
    val personalTotalWords: Int = 0,
    val isLoadingPersonalSessions: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class FlashcardViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val vocabularyRepository: VocabularyRepository,
    private val flashcardSessionRepository: FlashcardSessionRepository,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : ViewModel() {

    private val _uiState = MutableStateFlow(FlashcardUiState())
    val uiState: StateFlow<FlashcardUiState> = _uiState.asStateFlow()

    private val vocabularyCategoryCache = mutableMapOf<String, List<Vocabulary>>()
    private val sessionsCategoryCache = mutableMapOf<String, List<FlashcardSession>>()
    private var categoryListCached = false

    companion object {
        private const val TAG = "FlashcardViewModel"
    }

    fun loadCategories(forceRefresh: Boolean = false) {
        if (!forceRefresh && categoryListCached && _uiState.value.categories.isNotEmpty()) {
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCategories = true, errorMessage = null) }
            try {
                val allCategories = categoryRepository.getAllCategories()
                val items = coroutineScope {
                    allCategories.map { category ->
                        async {
                            val wordCount = categoryRepository.getVocabularyCountForCategory(category.categoryId)
                            CategoryWordCountItem(category, wordCount)
                        }
                    }.awaitAll()
                }.sortedBy { it.category.categoryName }

                categoryListCached = true
                _uiState.update {
                    it.copy(categories = items, isLoadingCategories = false)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading categories", e)
                _uiState.update {
                    it.copy(
                        isLoadingCategories = false,
                        errorMessage = "Lỗi khi tải danh mục: ${e.message}"
                    )
                }
            }
        }
    }

    fun loadSessionsByCategory(categoryId: String, forceRefresh: Boolean = false) {
        if (!forceRefresh && sessionsCategoryCache.containsKey(categoryId)) {
            _uiState.update {
                it.copy(
                    sessions = sessionsCategoryCache[categoryId].orEmpty(),
                    isLoadingSessions = false
                )
            }
            refreshCategorySessionsStatus(categoryId)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSessions = true, errorMessage = null) }
            try {
                val vocabs = vocabularyCategoryCache[categoryId]
                    ?: vocabularyRepository.getVocabularyByCategory(categoryId).also {
                        vocabularyCategoryCache[categoryId] = it
                    }

                if (vocabs.isEmpty()) {
                    _uiState.update { it.copy(sessions = emptyList(), isLoadingSessions = false) }
                    return@launch
                }

                val wordsPerSession = 20
                val sessionCount = (vocabs.size + wordsPerSession - 1) / wordsPerSession
                val initialSessions = (1..sessionCount).map { i ->
                    val startIdx = (i - 1) * wordsPerSession
                    val endIdx = minOf(i * wordsPerSession, vocabs.size)
                    val slice = vocabs.subList(startIdx, endIdx)
                    FlashcardSession(
                        sessionId = "$categoryId-session-$i",
                        categoryId = categoryId,
                        sessionNumber = i,
                        wordCount = slice.size,
                        vocabIds = slice.map { it.vocab_id }
                    )
                }

                sessionsCategoryCache[categoryId] = initialSessions
                _uiState.update { it.copy(sessions = initialSessions, isLoadingSessions = false) }

                val updated = coroutineScope {
                    initialSessions.map { session ->
                        async {
                            try {
                                val (learnedCount, progressPercentage) = flashcardSessionRepository
                                    .calculateSessionStats(session.sessionId, session.wordCount)
                                val status = when {
                                    learnedCount >= session.wordCount -> "completed"
                                    learnedCount > 0 -> "in_progress"
                                    else -> "not_started"
                                }
                                session.copy(
                                    learnedCount = learnedCount,
                                    progressPercentage = progressPercentage,
                                    status = status
                                )
                            } catch (e: Exception) {
                                Log.e(TAG, "Error calculating stats for ${session.sessionId}", e)
                                session
                            }
                        }
                    }.awaitAll()
                }
                sessionsCategoryCache[categoryId] = updated
                _uiState.update { it.copy(sessions = updated) }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading sessions for $categoryId", e)
                _uiState.update {
                    it.copy(
                        sessions = emptyList(),
                        isLoadingSessions = false,
                        errorMessage = "Lỗi khi tải buổi học: ${e.message}"
                    )
                }
            }
        }
    }

    fun refreshCategorySessionsStatus(categoryId: String) {
        val current = _uiState.value.sessions
        if (current.isEmpty()) return
        viewModelScope.launch {
            val updated = coroutineScope {
                current.map { session ->
                    async {
                        try {
                            val (learnedCount, progressPercentage) = flashcardSessionRepository
                                .calculateSessionStats(session.sessionId, session.wordCount)
                            val status = when {
                                learnedCount >= session.wordCount -> "completed"
                                learnedCount > 0 -> "in_progress"
                                else -> "not_started"
                            }
                            session.copy(
                                learnedCount = learnedCount,
                                progressPercentage = progressPercentage,
                                status = status
                            )
                        } catch (e: Exception) {
                            session
                        }
                    }
                }.awaitAll()
            }
            sessionsCategoryCache[categoryId] = updated
            _uiState.update { it.copy(sessions = updated) }
        }
    }

    fun loadPersonalVocabularySessions(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPersonalSessions = true, errorMessage = null) }
            try {
                val result = vocabularyRepository.getUserPersonalVocabulary(forceRefresh = forceRefresh)
                if (!result.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isLoadingPersonalSessions = false,
                            personalSessions = emptyList(),
                            personalTotalWords = 0,
                            errorMessage = "Lỗi tải từ vựng cá nhân: ${result.exceptionOrNull()?.message}"
                        )
                    }
                    return@launch
                }

                val vocabList = result.getOrNull().orEmpty()
                if (vocabList.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoadingPersonalSessions = false,
                            personalSessions = emptyList(),
                            personalTotalWords = 0
                        )
                    }
                    return@launch
                }

                val wordsPerSession = 10
                val totalSessions = (vocabList.size + wordsPerSession - 1) / wordsPerSession
                val initialSessions = (1..totalSessions).map { sessionNumber ->
                    val startIdx = (sessionNumber - 1) * wordsPerSession
                    val endIdx = minOf(startIdx + wordsPerSession, vocabList.size)
                    val slice = vocabList.subList(startIdx, endIdx)
                    FlashcardSession(
                        sessionId = "personal-vocab-session-$sessionNumber",
                        categoryId = "personal_vocabulary",
                        sessionNumber = sessionNumber,
                        wordCount = slice.size,
                        vocabIds = slice.map { it.vocab_id },
                        createdAt = System.currentTimeMillis()
                    )
                }

                _uiState.update {
                    it.copy(
                        personalSessions = initialSessions,
                        personalTotalWords = vocabList.size,
                        isLoadingPersonalSessions = false
                    )
                }

                val updated = coroutineScope {
                    initialSessions.map { session ->
                        async {
                            try {
                                val latestId = getLatestPersonalSessionId(session.sessionId)
                                val (learnedCount, progressPercentage) = flashcardSessionRepository
                                    .calculateSessionStats(latestId, session.wordCount)
                                val status = when {
                                    learnedCount >= session.wordCount -> "completed"
                                    learnedCount > 0 -> "in_progress"
                                    else -> "not_started"
                                }
                                session.copy(
                                    learnedCount = learnedCount,
                                    progressPercentage = progressPercentage,
                                    status = status
                                )
                            } catch (e: Exception) {
                                session
                            }
                        }
                    }.awaitAll()
                }
                _uiState.update { it.copy(personalSessions = updated) }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading personal vocab sessions", e)
                _uiState.update {
                    it.copy(
                        isLoadingPersonalSessions = false,
                        errorMessage = "Lỗi: ${e.message}"
                    )
                }
            }
        }
    }

    suspend fun resolveLatestPersonalSession(session: FlashcardSession): Pair<String, Boolean> {
        val latestId = getLatestPersonalSessionId(session.sessionId)
        val (learnedCount, _) = flashcardSessionRepository.calculateSessionStats(latestId, session.wordCount)
        return latestId to (learnedCount >= session.wordCount)
    }

    suspend fun createRetryPersonalSession(baseSessionId: String): String {
        val newSessionId = "$baseSessionId-${System.currentTimeMillis()}"
        try {
            val newSession = mapOf(
                "sessionId" to newSessionId,
                "userId" to auth.currentUser?.uid,
                "categoryId" to "personal_vocabulary",
                "startTime" to System.currentTimeMillis(),
                "endTime" to 0L,
                "wordsReviewed" to 0
            )
            firestore.collection("Learning_Session")
                .document(newSessionId)
                .set(newSession)
                .await()
        } catch (e: Exception) {
            Log.e(TAG, "Error creating retry personal session", e)
        }
        return newSessionId
    }

    private suspend fun getLatestPersonalSessionId(baseSessionId: String): String {
        return try {
            val userId = auth.currentUser?.uid ?: return baseSessionId
            val snapshot = firestore.collection("Learning_Session")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            snapshot.documents
                .filter { doc ->
                    val docSessionId = doc.getString("sessionId") ?: ""
                    docSessionId == baseSessionId || docSessionId.startsWith("$baseSessionId-")
                }
                .maxByOrNull { it.getLong("startTime") ?: 0L }
                ?.getString("sessionId")
                ?: baseSessionId
        } catch (e: Exception) {
            Log.e(TAG, "Error resolving latest personal session ID", e)
            baseSessionId
        }
    }

    fun clearSessionsCache(categoryId: String) {
        sessionsCategoryCache.remove(categoryId)
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
