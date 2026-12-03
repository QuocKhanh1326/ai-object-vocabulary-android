package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.ExampleSentence
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseExampleSentenceService @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val sentenceCollection = firestore.collection("example_sentences")

    suspend fun addExampleSentence(sentence: ExampleSentence) {
        sentenceCollection.document(sentence.exampleSentenceId).set(sentence).await()
    }

    suspend fun getExampleSentences(vocabId: String): List<ExampleSentence> {
        return sentenceCollection
            .whereEqualTo("vocabId", vocabId)
            .get()
            .await()
            .toObjects(ExampleSentence::class.java)
    }

    suspend fun updateExampleSentence(sentence: ExampleSentence) {
        sentenceCollection.document(sentence.exampleSentenceId).set(sentence).await()
    }

    suspend fun deleteExampleSentence(sentenceId: String) {
        sentenceCollection.document(sentenceId).delete().await()
    }

    suspend fun deleteExampleSentencesForVocab(vocabId: String) {
        val batch = firestore.batch()
        val documents = sentenceCollection
            .whereEqualTo("vocabId", vocabId)
            .get()
            .await()

        documents.forEach { document ->
            batch.delete(document.reference)
        }

        batch.commit().await()
    }
}
