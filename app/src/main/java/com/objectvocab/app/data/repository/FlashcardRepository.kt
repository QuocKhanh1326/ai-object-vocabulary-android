package com.objectvocab.app.data.repository

import com.objectvocab.app.data.model.Flashcard
import com.objectvocab.app.data.model.UserVocabulary
import com.objectvocab.app.data.remote.firebase.FirebaseFlashcardService
import java.util.Date
import javax.inject.Inject

class FlashcardRepository @Inject constructor(
    private val flashcardService: FirebaseFlashcardService
) {

    suspend fun createFlashcard(flashcard: Flashcard) {
        flashcardService.createFlashcard(flashcard)
    }

    suspend fun getFlashcardsForReview(userId: String, currentDate: Date): List<Flashcard> {
        return flashcardService.getFlashcardsForReview(userId, currentDate)
    }

    suspend fun updateFlashcard(flashcard: Flashcard) {
        flashcardService.updateFlashcard(flashcard)
    }

    suspend fun deleteFlashcard(flashcardId: String) {
        flashcardService.deleteFlashcard(flashcardId)
    }

    suspend fun getFlashcardsByUserVocab(userVocabId: String): List<Flashcard> {
        return flashcardService.getFlashcardsByUserVocab(userVocabId)
    }

    suspend fun addUserVocabulary(userVocab: UserVocabulary) {
        flashcardService.addUserVocabulary(userVocab)
    }

    suspend fun getUserVocabularies(userId: String): List<UserVocabulary> {
        return flashcardService.getUserVocabularies(userId)
    }

    suspend fun updateUserVocabularyStatus(userVocabId: String, status: String) {
        flashcardService.updateUserVocabularyStatus(userVocabId, status)
    }

    suspend fun deleteUserVocabulary(userVocabId: String) {

        val flashcards = getFlashcardsByUserVocab(userVocabId)
        flashcards.forEach { flashcard ->
            deleteFlashcard(flashcard.flashcardId)
        }

        flashcardService.deleteUserVocabulary(userVocabId)
    }
}
