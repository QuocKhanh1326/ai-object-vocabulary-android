package com.objectvocab.app.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.objectvocab.app.data.repository.VocabularyRepository
import com.objectvocab.app.domain.model.Vocabulary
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

data class PersonalVocabularyUiState(
    val allVocabulary: List<Vocabulary> = emptyList(),
    val filteredVocabulary: List<Vocabulary> = emptyList(),
    val searchQuery: String = "",
    val reviewedTodayCount: Int = 0,
    val isLoading: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class PersonalVocabularyViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val vocabularyRepository: VocabularyRepository,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(PersonalVocabularyUiState())
    val uiState: StateFlow<PersonalVocabularyUiState> = _uiState.asStateFlow()

    companion object {
        private const val TAG = "PersonalVocabVM"
    }

    init {
        loadVocabulary()
    }

    fun loadVocabulary(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val result = vocabularyRepository.getUserPersonalVocabulary(forceRefresh = forceRefresh)
                if (result.isSuccess) {
                    val list = result.getOrNull() ?: emptyList()
                    prefs.edit().putInt("vocabulary_count", list.size).apply()
                    _uiState.update { current ->
                        current.copy(
                            allVocabulary = list,
                            filteredVocabulary = filterList(list, current.searchQuery),
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, message = "Lỗi tải dữ liệu") }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading personal vocabulary", e)
                _uiState.update { it.copy(isLoading = false, message = "Lỗi: ${e.message}") }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { current ->
            current.copy(
                searchQuery = query,
                filteredVocabulary = filterList(current.allVocabulary, query)
            )
        }
    }

    fun deleteVocabulary(vocabulary: Vocabulary) {
        viewModelScope.launch {
            try {
                val userId = auth.currentUser?.uid ?: return@launch
                val snapshot = firestore.collection("UserVocabulary")
                    .whereEqualTo("userId", userId)
                    .whereEqualTo("vocabId", vocabulary.vocab_id)
                    .get()
                    .await()

                if (snapshot.documents.isNotEmpty()) {
                    val docId = snapshot.documents[0].id
                    firestore.collection("UserVocabulary")
                        .document(docId)
                        .delete()
                        .await()

                    vocabularyRepository.clearPersonalVocabularyCache()
                    _uiState.update { it.copy(message = "Đã xóa \"${vocabulary.englishName}\"") }
                    loadVocabulary(forceRefresh = true)
                } else {
                    _uiState.update { it.copy(message = "Không tìm thấy từ vựng") }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error deleting vocabulary", e)
                _uiState.update { it.copy(message = "Lỗi xóa: ${e.message}") }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun filterList(list: List<Vocabulary>, query: String): List<Vocabulary> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return list
        return list.filter {
            it.englishName.contains(trimmed, ignoreCase = true) ||
                it.vietnameseName.contains(trimmed, ignoreCase = true)
        }
    }
}
