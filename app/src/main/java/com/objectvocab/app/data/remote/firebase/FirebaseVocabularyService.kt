package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.Vocabulary
import com.objectvocab.app.data.model.VocabularyRelation
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseVocabularyService @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val vocabularyCollection = firestore.collection("vocabulary")
    private val relationCollection = firestore.collection("vocabulary_relations")

    suspend fun createVocabulary(vocabulary: Vocabulary) {
        vocabularyCollection.document(vocabulary.vocabId).set(vocabulary).await()
    }

    suspend fun getAllVocabulary(): List<Vocabulary> {
        return vocabularyCollection.get().await().toObjects(Vocabulary::class.java)
    }

    suspend fun getVocabularyById(vocabId: String): Vocabulary? {
        return vocabularyCollection.document(vocabId).get().await().toObject(Vocabulary::class.java)
    }

    suspend fun getVocabularyByCategory(categoryId: String): List<Vocabulary> {
        return vocabularyCollection
            .whereEqualTo("categoryId", categoryId)
            .get()
            .await()
            .toObjects(Vocabulary::class.java)
    }

    suspend fun searchVocabulary(query: String): List<Vocabulary> {
        return vocabularyCollection
            .orderBy("vocab_word_en")
            .startAt(query)
            .endAt(query + "\uf8ff")
            .get()
            .await()
            .toObjects(Vocabulary::class.java)
    }

    suspend fun updateVocabulary(vocabulary: Vocabulary) {
        vocabularyCollection.document(vocabulary.vocabId).set(vocabulary).await()
    }

    suspend fun deleteVocabulary(vocabId: String) {
        vocabularyCollection.document(vocabId).delete().await()

        val batch = firestore.batch()
        val relationsToDelete = relationCollection
            .whereEqualTo("vocabId", vocabId)
            .get()
            .await()

        relationsToDelete.forEach { doc ->
            batch.delete(doc.reference)
        }
        batch.commit().await()
    }

    suspend fun getVocabularyRelations(vocabId: String): List<VocabularyRelation> {
        return relationCollection
            .whereEqualTo("vocabId", vocabId)
            .get()
            .await()
            .toObjects(VocabularyRelation::class.java)
    }

    suspend fun addVocabularyRelation(relation: VocabularyRelation) {
        relationCollection.document(relation.relationId).set(relation).await()
    }

    suspend fun removeVocabularyRelation(relationId: String) {
        relationCollection.document(relationId).delete().await()
    }
}
