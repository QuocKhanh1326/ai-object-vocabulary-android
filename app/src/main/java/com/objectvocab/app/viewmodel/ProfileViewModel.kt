package com.objectvocab.app.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.objectvocab.app.data.repository.VocabularyRepository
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

data class ProfileUiState(
    val userName: String = "User",
    val userEmail: String = "",
    val vocabularyCount: Int = 0,
    val isLoggedOut: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val vocabularyRepository: VocabularyRepository,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    companion object {
        private const val PREFS_NAME = "user_prefs"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_VOCABULARY_COUNT = "vocabulary_count"
        private const val TAG = "ProfileViewModel"
    }

    init {
        loadInitialFromCache()
        refresh()
    }

    private fun loadInitialFromCache() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            val cachedName = prefs.getString(KEY_USER_NAME, null)
            val cachedCount = prefs.getInt(KEY_VOCABULARY_COUNT, 0)
            _uiState.update {
                it.copy(
                    userName = cachedName ?: currentUser.displayName ?: "User",
                    userEmail = currentUser.email ?: "",
                    vocabularyCount = cachedCount
                )
            }
        }
    }

    fun refresh() {
        val currentUser = auth.currentUser ?: return
        viewModelScope.launch {
            try {
                val result = vocabularyRepository.getUserPersonalVocabulary()
                if (result.isSuccess) {
                    val count = result.getOrNull()?.size ?: 0
                    prefs.edit().putInt(KEY_VOCABULARY_COUNT, count).apply()
                    _uiState.update { it.copy(vocabularyCount = count) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading vocabulary count", e)
            }
        }

        viewModelScope.launch {
            try {
                val doc = firestore.collection("users").document(currentUser.uid).get().await()
                if (doc.exists()) {
                    val name = doc.getString("userName") ?: "User"
                    prefs.edit().putString(KEY_USER_NAME, name).apply()
                    _uiState.update { it.copy(userName = name) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading user profile", e)
            }
        }
    }

    fun logout() {
        try {
            auth.signOut()
            prefs.edit().remove(KEY_USER_NAME).apply()
            _uiState.update { it.copy(isLoggedOut = true, message = "Đã đăng xuất") }
        } catch (e: Exception) {
            Log.e(TAG, "Logout error", e)
            _uiState.update { it.copy(message = "Lỗi đăng xuất") }
        }
    }

    fun consumeLogout() {
        _uiState.update { it.copy(isLoggedOut = false) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
