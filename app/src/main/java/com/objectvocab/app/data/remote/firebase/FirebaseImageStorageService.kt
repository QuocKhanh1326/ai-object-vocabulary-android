package com.objectvocab.app.data.remote.firebase

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject

class FirebaseImageStorageService @Inject constructor(
    private val storage: FirebaseStorage
) {
    private val imagesRef = storage.reference.child("images")

    suspend fun uploadImage(imageUri: Uri): String {
        val filename = "${UUID.randomUUID()}.jpg"
        val imageRef = imagesRef.child(filename)

        return imageRef.putFile(imageUri).await().storage.downloadUrl.await().toString()
    }

    suspend fun uploadDetectionImage(imageUri: Uri, detectionId: String): String {
        val imageRef = imagesRef.child("detections/$detectionId.jpg")
        return imageRef.putFile(imageUri).await().storage.downloadUrl.await().toString()
    }

    suspend fun deleteImage(imageUrl: String) {
        val imageRef = storage.getReferenceFromUrl(imageUrl)
        imageRef.delete().await()
    }
}
