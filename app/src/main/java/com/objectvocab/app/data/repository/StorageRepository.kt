package com.objectvocab.app.data.repository

import android.net.Uri
import com.objectvocab.app.data.remote.firebase.FirebaseImageStorageService
import javax.inject.Inject

class StorageRepository @Inject constructor(
    private val storageService: FirebaseImageStorageService
) {
    suspend fun uploadImage(imageUri: Uri): String {
        return storageService.uploadImage(imageUri)
    }

    suspend fun uploadDetectionImage(imageUri: Uri, detectionId: String): String {
        return storageService.uploadDetectionImage(imageUri, detectionId)
    }

    suspend fun deleteImage(imageUrl: String) {
        storageService.deleteImage(imageUrl)
    }
}
