package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.Flashcard
import com.objectvocab.app.data.model.UserVocabulary
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject

class FirebaseFlashcardService @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val flashcardCollection = firestore.collection("flashcards")
    private val userVocabCollection = firestore.collection("user_vocabulary")

    suspend fun createFlashcard(flashcard: Flashcard) {
        flashcardCollection.document(flashcard.flashcardId).set(flashcard).await()
    }

    suspend fun getFlashcardsForReview(userId: String, currentDate: Date): List<Flashcard> {
        return flashcardCollection
            .whereEqualTo("userId", userId)
            .whereLessThanOrEqualTo("nextReviewDate", currentDate)
            .orderBy("nextReviewDate", Query.Direction.ASCENDING)
            .get()
            .await()
            .toObjects(Flashcard::class.java)
    }

    suspend fun updateFlashcard(flashcard: Flashcard) {
        flashcardCollection.document(flashcard.flashcardId).set(flashcard).await()
    }

    suspend fun deleteFlashcard(flashcardId: String) {
        flashcardCollection.document(flashcardId).delete().await()
    }

    suspend fun getFlashcardsByUserVocab(userVocabId: String): List<Flashcard> {
        return flashcardCollection
            .whereEqualTo("userVocabId", userVocabId)
            .get()
            .await()
            .toObjects(Flashcard::class.java)
    }

    suspend fun addUserVocabulary(userVocab: UserVocabulary) {
        userVocabCollection.document(userVocab.userVocabId).set(userVocab).await()
    }

    suspend fun getUserVocabularies(userId: String): List<UserVocabulary> {
        return userVocabCollection
            .whereEqualTo("userId", userId)
            .orderBy("addedDate", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(UserVocabulary::class.java)
    }

    suspend fun updateUserVocabularyStatus(userVocabId: String, status: String) {
        userVocabCollection.document(userVocabId)
            .update("userVocabStatus", status)
            .await()
    }

    suspend fun deleteUserVocabulary(userVocabId: String) {
        userVocabCollection.document(userVocabId).delete().await()
    }
}
