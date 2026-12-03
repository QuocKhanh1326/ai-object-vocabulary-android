package com.objectvocab.app.data.repository

import com.objectvocab.app.data.model.User
import com.objectvocab.app.data.remote.firebase.FirebaseAuthService
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val authService: FirebaseAuthService
) {
    suspend fun signUp(email: String, password: String, user: User) {
        authService.signUp(email, password, user)
    }

    suspend fun signIn(email: String, password: String) {
        authService.signIn(email, password)
    }

    suspend fun isCurrentUserEmailVerified(): Boolean {
        return authService.isCurrentUserEmailVerified()
    }

    suspend fun resendVerificationEmail(email: String, password: String) {
        authService.resendVerificationEmail(email, password)
    }

    suspend fun sendPasswordResetEmail(email: String) {
        authService.sendPasswordResetEmail(email)
    }

    fun signOut() {
        authService.signOut()
    }

    suspend fun getCurrentUser(): User? {
        return authService.getCurrentUser()
    }

    suspend fun updateUserProfile(user: User) {
        authService.updateUserProfile(user)
    }
}
