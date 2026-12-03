package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseAuthService @Inject constructor(
    private val auth: FirebaseAuth,
    firestore: FirebaseFirestore
) {
    private val userCollection = firestore.collection("users")

    suspend fun signUp(email: String, password: String, user: User) {
        try {
            android.util.Log.d("FirebaseAuthService", "Starting signUp for email: $email")
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            android.util.Log.d("FirebaseAuthService", "User created in Firebase Auth")

            val userId = authResult.user?.uid ?: throw IllegalStateException("Failed to create user")
            user.userId = userId

            android.util.Log.d("FirebaseAuthService", "Saving user to Firestore: $userId")
            try {
                userCollection.document(userId).set(user).await()
                android.util.Log.d("FirebaseAuthService", "User saved to Firestore successfully")
            } catch (firestoreError: Exception) {

                android.util.Log.w("FirebaseAuthService", "Firestore save failed but Auth succeeded: ${firestoreError.message}")
            }

            authResult.user?.sendEmailVerification()?.await()
            android.util.Log.d("FirebaseAuthService", "Verification email sent to $email")
        } catch (e: Exception) {
            android.util.Log.e("FirebaseAuthService", "SignUp error: ${e.message}", e)

            val errorMessage = when {
                e.message?.contains("email address is already in use") == true -> "Email này đã được đăng ký. Vui lòng dùng email khác."
                e.message?.contains("The password is invalid") == true -> "Mật khẩu phải có ít nhất 6 ký tự."
                e.message?.contains("invalid email address") == true -> "Email không hợp lệ."
                e.message?.contains("network") == true -> "Lỗi kết nối. Vui lòng kiểm tra internet của bạn."
                else -> "Đăng ký thất bại: ${e.message ?: "Lỗi không xác định"}"
            }
            throw Exception(errorMessage, e)
        }
    }

    suspend fun signIn(email: String, password: String) {
        try {
            android.util.Log.d("FirebaseAuthService", "Attempting signIn for email: $email")
            auth.signInWithEmailAndPassword(email, password).await()
            android.util.Log.d("FirebaseAuthService", "SignIn successful")
        } catch (e: Exception) {

            android.util.Log.e("FirebaseAuthService", "SignIn error - Full message: ${e.message}", e)
            android.util.Log.e("FirebaseAuthService", "SignIn error - Exception type: ${e.javaClass.simpleName}")

            val errorCode = e.message?.lowercase() ?: ""

            android.util.Log.e("FirebaseAuthService", "SignIn error - Error code (lowercase): $errorCode")

            when {

                errorCode.contains("user-not-found") ||
                errorCode.contains("no user record") ||
                errorCode.contains("user not found") ||
                errorCode.contains("there is no user") ||
                errorCode.contains("email address") && errorCode.contains("not found") -> {
                    android.util.Log.d("FirebaseAuthService", "Error type: USER_NOT_FOUND")
                    throw Exception("USER_NOT_FOUND: Email không tồn tại trong hệ thống")
                }

                errorCode.contains("wrong-password") ||
                errorCode.contains("password is invalid") ||
                errorCode.contains("invalid-credential") ||
                errorCode.contains("invalid credential") ||
                errorCode.contains("credentials") -> {
                    android.util.Log.d("FirebaseAuthService", "Error type: INVALID_CREDENTIALS")
                    throw Exception("INVALID_CREDENTIALS: Mật khẩu không chính xác")
                }

                errorCode.contains("invalid-email") ||
                errorCode.contains("badly formatted") ||
                errorCode.contains("malformed") -> {
                    android.util.Log.d("FirebaseAuthService", "Error type: INVALID_EMAIL")
                    throw Exception("INVALID_EMAIL: Định dạng email không đúng")
                }

                errorCode.contains("disabled") ||
                errorCode.contains("user-disabled") -> {
                    android.util.Log.d("FirebaseAuthService", "Error type: ACCOUNT_DISABLED")
                    throw Exception("ACCOUNT_DISABLED: Tài khoản đã bị khóa")
                }

                errorCode.contains("network") ||
                errorCode.contains("connection") -> {
                    android.util.Log.d("FirebaseAuthService", "Error type: NETWORK_ERROR")
                    throw Exception("NETWORK_ERROR: Lỗi kết nối mạng")
                }

                errorCode.contains("too-many-requests") ||
                errorCode.contains("too many") -> {
                    android.util.Log.d("FirebaseAuthService", "Error type: TOO_MANY_REQUESTS")
                    throw Exception("TOO_MANY_REQUESTS: Quá nhiều lần thử")
                }

                else -> {
                    android.util.Log.w("FirebaseAuthService", "Error type: AUTH_ERROR (unknown)")
                    throw Exception("AUTH_ERROR: ${e.message}")
                }
            }
        }
    }

    suspend fun isCurrentUserEmailVerified(): Boolean {
        val firebaseUser = auth.currentUser ?: return false
        try {
            firebaseUser.reload().await()
        } catch (e: Exception) {
            android.util.Log.w("FirebaseAuthService", "Reload user failed: ${e.message}")
        }
        return auth.currentUser?.isEmailVerified == true
    }

    suspend fun resendVerificationEmail(email: String, password: String) {
        try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val user = result.user ?: throw IllegalStateException("Không tìm thấy tài khoản")
            user.sendEmailVerification().await()
        } finally {
            try {
                auth.signOut()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun sendPasswordResetEmail(email: String) {
        try {
            auth.sendPasswordResetEmail(email).await()
            android.util.Log.d("FirebaseAuthService", "Password reset email sent to $email")
        } catch (e: Exception) {
            val errorCode = e.message?.lowercase() ?: ""
            when {
                errorCode.contains("user-not-found") || errorCode.contains("no user record") ->
                    throw Exception("USER_NOT_FOUND: Email chưa được đăng ký trong hệ thống")
                errorCode.contains("invalid-email") || errorCode.contains("badly formatted") ->
                    throw Exception("INVALID_EMAIL: Định dạng email không hợp lệ")
                errorCode.contains("too-many-requests") || errorCode.contains("too many") ->
                    throw Exception("TOO_MANY_REQUESTS: Quá nhiều yêu cầu. Vui lòng thử lại sau vài phút")
                errorCode.contains("network") || errorCode.contains("connection") ->
                    throw Exception("NETWORK_ERROR: Lỗi kết nối mạng")
                else -> throw Exception("Gửi email đặt lại mật khẩu thất bại: ${e.message ?: "Lỗi không xác định"}", e)
            }
        }
    }

    fun signOut() {
        try {
            auth.signOut()
        } catch (e: Exception) {
            throw Exception("Đăng xuất thất bại: ${e.message}", e)
        }
    }

    suspend fun getCurrentUser(): User? {
        return try {
            val firebaseUser = auth.currentUser ?: return null
            userCollection.document(firebaseUser.uid).get().await().toObject(User::class.java)
        } catch (e: Exception) {
            throw Exception("Lấy thông tin người dùng thất bại: ${e.message}", e)
        }
    }

    suspend fun updateUserProfile(user: User) {
        try {
            userCollection.document(user.userId).set(user).await()
        } catch (e: Exception) {
            throw Exception("Cập nhật hồ sơ thất bại: ${e.message}", e)
        }
    }
}
