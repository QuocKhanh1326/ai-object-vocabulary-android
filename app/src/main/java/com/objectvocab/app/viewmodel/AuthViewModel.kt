package com.objectvocab.app.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.objectvocab.app.data.model.User
import com.objectvocab.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val currentUser: User? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val registerSuccess: Boolean = false,
    val needsEmailVerification: Boolean = false,
    val unverifiedEmail: String? = null,
    val resetPasswordSent: Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    successMessage = null,
                    needsEmailVerification = false
                )
            }
            try {
                authRepository.signIn(email, password)
                val isVerified = authRepository.isCurrentUserEmailVerified()
                if (!isVerified) {
                    try {
                        authRepository.signOut()
                    } catch (_: Exception) {
                    }
                    _uiState.update {
                        it.copy(
                            currentUser = null,
                            isLoading = false,
                            needsEmailVerification = true,
                            unverifiedEmail = email
                        )
                    }
                    return@launch
                }

                val user = authRepository.getCurrentUser()
                _uiState.update {
                    it.copy(
                        currentUser = user,
                        isLoading = false,
                        successMessage = if (user != null) "Đăng nhập thành công!" else null
                    )
                }
            } catch (e: Exception) {
                val errorMessage = handleFirebaseError(e)
                _uiState.update { it.copy(isLoading = false, errorMessage = errorMessage) }
            }
        }
    }

    fun signUp(email: String, password: String, name: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    successMessage = null,
                    registerSuccess = false
                )
            }
            try {
                val user = User(
                    userName = name,
                    userEmail = email,
                    roleId = "USER",
                    createdAt = System.currentTimeMillis()
                )
                authRepository.signUp(email, password, user)

                try {
                    authRepository.signOut()
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                delay(300)
                _uiState.update {
                    it.copy(
                        currentUser = null,
                        isLoading = false,
                        successMessage = "Đăng ký thành công! Vui lòng mở hộp thư (kể cả Spam) và nhấn link xác thực email trước khi đăng nhập.",
                        registerSuccess = true
                    )
                }
            } catch (e: Exception) {
                val errorMessage = handleFirebaseError(e)
                _uiState.update { it.copy(isLoading = false, errorMessage = errorMessage) }
            }
        }
    }

    fun resendVerificationEmail(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            try {
                authRepository.resendVerificationEmail(email, password)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        needsEmailVerification = false,
                        successMessage = "Đã gửi lại email xác thực tới $email. Vui lòng kiểm tra hộp thư!"
                    )
                }
            } catch (e: Exception) {
                val errorMessage = handleFirebaseError(e)
                _uiState.update { it.copy(isLoading = false, errorMessage = errorMessage) }
            }
        }
    }

    fun sendPasswordResetEmail(email: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            try {
                authRepository.sendPasswordResetEmail(email)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        resetPasswordSent = true,
                        successMessage = "Đã gửi liên kết đặt lại mật khẩu tới $email"
                    )
                }
            } catch (e: Exception) {
                val errorMessage = handleFirebaseError(e)
                _uiState.update { it.copy(isLoading = false, errorMessage = errorMessage) }
            }
        }
    }

    fun resetPasswordFlowState() {
        _uiState.update { it.copy(resetPasswordSent = false, errorMessage = null, successMessage = null) }
    }

    fun dismissVerificationDialog() {
        _uiState.update { it.copy(needsEmailVerification = false) }
    }

    fun clearSessionState() {
        _uiState.update {
            it.copy(
                currentUser = null,
                errorMessage = null,
                successMessage = null,
                needsEmailVerification = false
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                authRepository.signOut()
                _uiState.update { it.copy(currentUser = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun updateUserProfile(user: User) {
        viewModelScope.launch {
            try {
                authRepository.updateUserProfile(user)
                _uiState.update { it.copy(currentUser = user) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun consumeRegisterSuccess() {
        _uiState.update { it.copy(registerSuccess = false) }
    }

    private fun handleFirebaseError(exception: Exception): String {
        val message = exception.message ?: "Đã xảy ra lỗi không xác định"
        Log.d("AuthViewModel", "Handling error: $message")

        return when {
            message.startsWith("USER_NOT_FOUND:") -> "Tài khoản không tồn tại"
            message.startsWith("INVALID_CREDENTIALS:") -> "Thông tin đăng nhập không chính xác"
            message.startsWith("INVALID_EMAIL:") -> "Định dạng email không hợp lệ"
            message.startsWith("ACCOUNT_DISABLED:") -> "Tài khoản đã bị vô hiệu hóa"
            message.startsWith("NETWORK_ERROR:") -> "Lỗi kết nối mạng. Vui lòng kiểm tra internet của bạn"
            message.startsWith("TOO_MANY_REQUESTS:") -> "Quá nhiều yêu cầu. Vui lòng thử lại sau vài phút"

            message.contains("user-not-found", ignoreCase = true) ||
                message.contains("There is no user record", ignoreCase = true) ||
                message.contains("user not found", ignoreCase = true) -> "Tài khoản không tồn tại"

            message.contains("wrong-password", ignoreCase = true) ||
                message.contains("The password is invalid", ignoreCase = true) ||
                message.contains("invalid-credential", ignoreCase = true) ||
                message.contains("invalid credential", ignoreCase = true) -> "Thông tin đăng nhập không chính xác"

            message.contains("email-already-in-use", ignoreCase = true) ||
                message.contains("email address is already in use", ignoreCase = true) ||
                message.contains("Email này đã được đăng ký", ignoreCase = true) ->
                "Email này đã được sử dụng. Vui lòng sử dụng email khác."

            message.contains("invalid-email", ignoreCase = true) ->
                "Định dạng email không hợp lệ."

            message.contains("weak-password", ignoreCase = true) ->
                "Mật khẩu quá yếu. Vui lòng chọn mật khẩu mạnh hơn (ít nhất 8 ký tự)."

            message.contains("network", ignoreCase = true) ->
                "Lỗi kết nối mạng. Vui lòng kiểm tra internet của bạn."

            message.contains("too-many-requests", ignoreCase = true) ->
                "Quá nhiều yêu cầu. Vui lòng thử lại sau vài phút."

            message.startsWith("AUTH_ERROR:") || message.contains("internal error", ignoreCase = true) ->
                "Thông tin đăng nhập không chính xác"

            else -> "Thông tin đăng nhập không chính xác"
        }
    }
}
