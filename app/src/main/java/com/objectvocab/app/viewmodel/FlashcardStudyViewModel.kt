package com.objectvocab.app.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.objectvocab.app.data.model.ExampleSentence
import com.objectvocab.app.data.model.LearningSession
import com.objectvocab.app.data.model.SrsCard
import com.objectvocab.app.data.repository.FlashcardSessionRepository
import com.objectvocab.app.data.repository.LearningRepository
import com.objectvocab.app.data.repository.SrsRepository
import com.objectvocab.app.data.repository.VocabularyRepository
import com.objectvocab.app.domain.model.Vocabulary
import com.objectvocab.app.utils.SpacedRepetitionEngine
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FlashcardStudyUiState(
    val categoryId: String = "",
    val categoryName: String = "Flashcard",
    val sessionNumber: Int = 1,
    val sessionId: String = "",
    val flashcards: List<Vocabulary> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val completedVocabIds: Set<String> = emptySet(),
    val requeuedVocabIds: Set<String> = emptySet(),
    val srsCards: Map<String, SrsCard> = emptyMap(),
    val exampleSentences: Map<String, List<ExampleSentence>> = emptyMap(),
    val isLoading: Boolean = true,
    val isSavingRating: Boolean = false,
    val showCompletionDialog: Boolean = false,
    val shouldNavigateBack: Boolean = false,
    val message: String? = null
) {
    val currentCard: Vocabulary?
        get() = flashcards.getOrNull(currentIndex)

    val currentSrsCard: SrsCard?
        get() = currentCard?.let { srsCards[it.vocab_id] }

    val isCurrentCardRequeued: Boolean
        get() = currentCard?.let { it.vocab_id in requeuedVocabIds } ?: false

    val currentExample: ExampleSentence?
        get() = currentCard?.let { exampleSentences[it.vocab_id]?.firstOrNull() }

    val isPersonalVocabulary: Boolean
        get() = categoryId == "personal_vocabulary"

    val isSrsReviewMode: Boolean
        get() = categoryId == "srs_review"
}

@HiltViewModel
class FlashcardStudyViewModel @Inject constructor(
    private val vocabularyRepository: VocabularyRepository,
    private val sessionRepository: FlashcardSessionRepository,
    private val learningRepository: LearningRepository,
    private val srsRepository: SrsRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(FlashcardStudyUiState())
    val uiState: StateFlow<FlashcardStudyUiState> = _uiState.asStateFlow()

    private var initializedKey: String? = null
    private var cardStartTime: Long = System.currentTimeMillis()
    private var learningSessionCreated = false

    companion object {
        private const val TAG = "FlashcardStudyVM"
    }

    fun initialize(
        categoryId: String,
        categoryName: String,
        sessionNumber: Int,
        sessionId: String,
        vocabIds: List<String>
    ) {
        val key = "$categoryId|$sessionId|${vocabIds.size}"
        if (initializedKey == key) return
        initializedKey = key

        _uiState.update {
            it.copy(
                categoryId = categoryId,
                categoryName = categoryName,
                sessionNumber = sessionNumber,
                sessionId = sessionId,
                isLoading = true
            )
        }

        viewModelScope.launch {
            try {
                val isSrsMode = categoryId == "srs_review"
                val loadedCards: List<Vocabulary> = if ((categoryId == "personal_vocabulary" || isSrsMode) && vocabIds.isNotEmpty()) {
                    val result = mutableListOf<Vocabulary>()
                    vocabIds.chunked(10).forEach { chunk ->
                        val batch = vocabularyRepository.getVocabularyBatch(chunk)
                        if (batch.isSuccess) {
                            result.addAll(batch.getOrNull().orEmpty())
                        }
                    }

                    if (isSrsMode) {
                        val byId = result.associateBy { it.vocab_id }
                        vocabIds.mapNotNull { byId[it] }
                    } else {
                        result
                    }
                } else {
                    val allCategoryVocabs = vocabularyRepository.getVocabularyByCategory(categoryId)
                    if (vocabIds.isNotEmpty()) {
                        val idSet = vocabIds.toSet()
                        allCategoryVocabs.filter { it.vocab_id in idSet }
                    } else {
                        allCategoryVocabs
                    }
                }

                if (loadedCards.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            message = "Không có từ vựng nào",
                            shouldNavigateBack = true
                        )
                    }
                    return@launch
                }

                val srsMap = try {
                    srsRepository.getUserSrsCards()
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading SRS map", e)
                    emptyMap()
                }

                val alreadyCompleted = if (isSrsMode) {
                    emptySet()
                } else {
                    val existingProgress = try {
                        sessionRepository.getSessionVocabProgressList(sessionId)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error loading existing session progress", e)
                        emptyList()
                    }
                    val validIds = loadedCards.map { it.vocab_id }.toSet()
                    existingProgress
                        .filter { it.action == "correct" && it.flashcardId in validIds }
                        .map { it.flashcardId }
                        .toSet()
                }

                val resumeIndex = loadedCards.indexOfFirst { it.vocab_id !in alreadyCompleted }
                    .let { if (it >= 0) it else 0 }

                cardStartTime = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        flashcards = loadedCards,
                        completedVocabIds = alreadyCompleted,
                        requeuedVocabIds = emptySet(),
                        srsCards = srsMap,
                        currentIndex = resumeIndex,
                        isFlipped = false,
                        isLoading = false
                    )
                }

                if (!learningSessionCreated && alreadyCompleted.isEmpty()) {
                    createLearningSession(sessionId, categoryId)
                } else {
                    learningSessionCreated = true
                }
                loadExampleSentences(loadedCards)
            } catch (e: Exception) {
                Log.e(TAG, "Error loading flashcards", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        message = "Lỗi tải từ vựng: ${e.message}",
                        shouldNavigateBack = true
                    )
                }
            }
        }
    }

    private fun createLearningSession(sessionId: String, categoryId: String) {
        viewModelScope.launch {
            try {
                val userId = auth.currentUser?.uid ?: return@launch
                val session = LearningSession(
                    sessionId = sessionId,
                    categoryId = categoryId,
                    startTime = System.currentTimeMillis(),
                    endTime = 0L,
                    sessionType = "vocabulary_review",
                    wordsReviewed = 0,
                    sessionDuration = 0L,
                    userId = userId
                )
                learningRepository.createLearningSession(session)
                learningSessionCreated = true
            } catch (e: Exception) {
                Log.e(TAG, "Error creating learning session", e)
            }
        }
    }

    private fun loadExampleSentences(cards: List<Vocabulary>) {
        viewModelScope.launch {
            try {
                val map = coroutineScope {
                    cards.map { vocab ->
                        async {
                            val result = vocabularyRepository.getExampleSentences(vocab.vocab_id)
                            vocab.vocab_id to if (result.isSuccess) result.getOrNull().orEmpty() else emptyList()
                        }
                    }.awaitAll().toMap()
                }
                _uiState.update { it.copy(exampleSentences = map) }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading example sentences", e)
            }
        }
    }

    fun toggleFlip() {
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun previousCard() {
        val current = _uiState.value
        if (current.currentIndex > 0) {
            cardStartTime = System.currentTimeMillis()
            _uiState.update {
                it.copy(currentIndex = it.currentIndex - 1, isFlipped = false)
            }
        }
    }

    fun nextCard() {
        val current = _uiState.value
        if (current.currentIndex < current.flashcards.lastIndex) {
            cardStartTime = System.currentTimeMillis()
            _uiState.update {
                it.copy(currentIndex = it.currentIndex + 1, isFlipped = false)
            }
        }
    }

    fun saveCurrentVocabulary() {
        val card = _uiState.value.currentCard ?: return
        viewModelScope.launch {
            try {
                val result = vocabularyRepository.addVocabularyToUserList(card)
                val msg = if (result.isSuccess) {
                    "Đã lưu: ${card.englishName}"
                } else {
                    "Từ vựng đã được lưu"
                }
                _uiState.update { it.copy(message = msg) }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "Lỗi: ${e.message}") }
            }
        }
    }

    fun rateDifficulty(difficulty: String) {
        val state = _uiState.value
        val card = state.currentCard ?: return
        if (state.isSavingRating) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRating = true) }
            try {
                if (!state.isSrsReviewMode && difficulty != "hard") {
                    val alreadyRated = sessionRepository.isVocabAlreadyRatedInSession(
                        sessionId = state.sessionId,
                        vocabId = card.vocab_id
                    )
                    if (alreadyRated.isSuccess && alreadyRated.getOrNull() == true) {
                        _uiState.update {
                            it.copy(
                                isSavingRating = false,
                                message = "Từ này đã được đánh giá rồi!"
                            )
                        }
                        markCompletedAndAdvance(card.vocab_id)
                        return@launch
                    }
                }

                val srsResult = srsRepository.recordReview(card.vocab_id, difficulty)
                val updatedSrsCard = srsResult.getOrNull()
                if (updatedSrsCard != null) {
                    _uiState.update {
                        it.copy(srsCards = it.srsCards + (card.vocab_id to updatedSrsCard))
                    }
                }

                val difficultyResult = vocabularyRepository.setVocabularyDifficulty(
                    vocabId = card.vocab_id,
                    difficultyLevel = difficulty
                )
                if (!difficultyResult.isSuccess) {
                    _uiState.update {
                        it.copy(isSavingRating = false, message = "Lỗi lưu mức độ nhớ")
                    }
                    return@launch
                }

                if (difficulty == "hard") {
                    requeueCurrentCard(card.vocab_id)
                    return@launch
                }

                val grade = when (difficulty) {
                    "easy" -> 5
                    "normal" -> 3
                    else -> 1
                }

                val durationMs = System.currentTimeMillis() - cardStartTime
                if (!state.isSrsReviewMode) {
                    val progressResult = sessionRepository.saveSessionProgress(
                        sessionId = state.sessionId,
                        vocabId = card.vocab_id,
                        action = "correct",
                        grade = grade,
                        durationMs = durationMs,
                        difficulty = difficulty
                    )
                    if (!progressResult.isSuccess) {
                        _uiState.update {
                            it.copy(isSavingRating = false, message = "Lỗi lưu tiến độ")
                        }
                        return@launch
                    }
                }

                learningRepository.incrementWordsReviewed(state.sessionId)
                _uiState.update { it.copy(isSavingRating = false) }
                markCompletedAndAdvance(card.vocab_id)
            } catch (e: Exception) {
                Log.e(TAG, "Error saving difficulty", e)
                _uiState.update { it.copy(isSavingRating = false, message = "Lỗi: ${e.message}") }
            }
        }
    }

    private fun requeueCurrentCard(vocabId: String) {
        val state = _uiState.value
        val cards = state.flashcards.toMutableList()
        val currentIdx = state.currentIndex
        if (currentIdx !in cards.indices) {
            _uiState.update { it.copy(isSavingRating = false) }
            return
        }

        val hardCard = cards.removeAt(currentIdx)
        cards.add(hardCard)

        val nextIdx = (currentIdx until cards.size)
            .firstOrNull { cards[it].vocab_id !in state.completedVocabIds }
            ?: cards.indexOfFirst { it.vocab_id !in state.completedVocabIds }
            .let { if (it >= 0) it else cards.lastIndex }

        cardStartTime = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                flashcards = cards,
                currentIndex = nextIdx,
                requeuedVocabIds = it.requeuedVocabIds + vocabId,
                isFlipped = false,
                isSavingRating = false
            )
        }
    }

    fun previewIntervalLabel(difficulty: String): String {
        return SpacedRepetitionEngine.previewIntervalLabel(_uiState.value.currentSrsCard, difficulty)
    }

    private fun markCompletedAndAdvance(vocabId: String) {
        val state = _uiState.value
        val updatedCompleted = state.completedVocabIds + vocabId
        val updatedRequeued = state.requeuedVocabIds - vocabId
        if (updatedCompleted.size >= state.flashcards.size) {
            _uiState.update {
                it.copy(
                    completedVocabIds = updatedCompleted,
                    requeuedVocabIds = updatedRequeued,
                    showCompletionDialog = true
                )
            }
            return
        }

        val nextIndex = (state.currentIndex until state.flashcards.size)
            .firstOrNull { state.flashcards[it].vocab_id !in updatedCompleted }
            ?: (0 until state.currentIndex)
                .firstOrNull { state.flashcards[it].vocab_id !in updatedCompleted }
            ?: state.currentIndex

        cardStartTime = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                completedVocabIds = updatedCompleted,
                requeuedVocabIds = updatedRequeued,
                currentIndex = nextIndex,
                isFlipped = false
            )
        }
    }

    fun finishCurrentSession() {
        val sessionId = _uiState.value.sessionId
        viewModelScope.launch {
            try {
                val success = learningRepository.finishLearningSession(sessionId)
                if (success) {
                    _uiState.update {
                        it.copy(showCompletionDialog = false, shouldNavigateBack = true)
                    }
                } else {
                    _uiState.update {
                        it.copy(message = "Lỗi khi kết thúc buổi học")
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "Lỗi: ${e.message}") }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
