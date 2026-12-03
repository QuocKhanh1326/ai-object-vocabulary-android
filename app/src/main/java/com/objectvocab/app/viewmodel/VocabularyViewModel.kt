package com.objectvocab.app.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.objectvocab.app.data.model.ExampleSentence
import com.objectvocab.app.data.model.Vocabulary as DataVocabulary
import com.objectvocab.app.data.repository.VocabularyRepository
import com.objectvocab.app.domain.model.Vocabulary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VocabularyUiState(
    val vocabularies: List<Vocabulary> = emptyList(),
    val currentVocabulary: Vocabulary? = null,
    val exampleSentences: List<ExampleSentence> = emptyList(),
    val synonyms: List<DataVocabulary> = emptyList(),
    val antonyms: List<DataVocabulary> = emptyList(),
    val isLoading: Boolean = false,
    val message: String? = null,
    val notFoundMessage: String? = null
)

@HiltViewModel
class VocabularyViewModel @Inject constructor(
    private val vocabularyRepository: VocabularyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VocabularyUiState())
    val uiState: StateFlow<VocabularyUiState> = _uiState.asStateFlow()

    companion object {
        private const val TAG = "VocabularyViewModel"
    }

    fun loadAllVocabulary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                vocabularyRepository.getAllVocabulary()
                    .onSuccess { list ->
                        _uiState.update { it.copy(vocabularies = list, isLoading = false) }
                    }
                    .onFailure { ex ->
                        _uiState.update { it.copy(isLoading = false, message = ex.message) }
                    }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, message = e.message) }
            }
        }
    }

    fun loadVocabularyDetail(vocabId: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    notFoundMessage = null,
                    currentVocabulary = null,
                    exampleSentences = emptyList(),
                    synonyms = emptyList(),
                    antonyms = emptyList()
                )
            }
            try {
                val vocabResult = vocabularyRepository.getVocabularyFromMainCollection(vocabId)
                vocabResult.onSuccess { dataVocab ->
                    val domainVocab = Vocabulary(
                        vocab_id = dataVocab.vocabId,
                        englishName = dataVocab.vocabWordEn,
                        vietnameseName = dataVocab.vocabVi,
                        pronunciation = dataVocab.vocabIPA,
                        partOfSpeech = dataVocab.vocabPartOfSpeech,
                        audioUrl = dataVocab.vocabAudioUrl,
                        confidence = 0f,
                        source = "SEARCH"
                    )
                    _uiState.update { it.copy(currentVocabulary = domainVocab, isLoading = false) }
                    loadExampleSentences(vocabId)
                    loadSynonyms(vocabId)
                    loadAntonyms(vocabId)
                }.onFailure { ex ->
                    Log.e(TAG, "Failed to load vocabulary $vocabId: ${ex.message}")
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            notFoundMessage = ex.message ?: "Không tìm thấy từ vựng hoặc chưa được cập nhật"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        notFoundMessage = e.message ?: "Không tìm thấy từ vựng"
                    )
                }
            }
        }
    }

    private fun loadExampleSentences(vocabId: String) {
        viewModelScope.launch {
            try {
                vocabularyRepository.getExampleSentences(vocabId)
                    .onSuccess { examples ->
                        _uiState.update { it.copy(exampleSentences = examples) }
                    }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading examples", e)
            }
        }
    }

    private fun loadSynonyms(vocabId: String) {
        viewModelScope.launch {
            try {
                vocabularyRepository.getRelatedVocabulary(vocabId, "synonym")
                    .onSuccess { list ->
                        _uiState.update { it.copy(synonyms = list) }
                    }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading synonyms", e)
            }
        }
    }

    private fun loadAntonyms(vocabId: String) {
        viewModelScope.launch {
            try {
                vocabularyRepository.getRelatedVocabulary(vocabId, "antonym")
                    .onSuccess { list ->
                        _uiState.update { it.copy(antonyms = list) }
                    }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading antonyms", e)
            }
        }
    }

    fun saveVocabulary(vocabulary: Vocabulary) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                vocabularyRepository.saveVocabulary(vocabulary)
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                message = "Đã lưu từ vựng: ${vocabulary.englishName}"
                            )
                        }
                    }
                    .onFailure { ex ->
                        _uiState.update { it.copy(isLoading = false, message = ex.message) }
                    }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, message = e.message) }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun clearVocabularyData() {
        _uiState.update {
            it.copy(
                currentVocabulary = null,
                exampleSentences = emptyList(),
                synonyms = emptyList(),
                antonyms = emptyList(),
                message = null,
                notFoundMessage = null
            )
        }
    }
}
