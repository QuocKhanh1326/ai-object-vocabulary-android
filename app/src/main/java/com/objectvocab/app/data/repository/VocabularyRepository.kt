package com.objectvocab.app.data.repository

import com.objectvocab.app.data.model.ExampleSentence
import com.objectvocab.app.data.model.VocabularyRelation
import com.objectvocab.app.domain.model.Vocabulary
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VocabularyRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    private fun extractAudioUrl(doc: DocumentSnapshot): String {
        return doc.getString("vocabAudioUrl")
            ?: doc.getString("audioUrl")
            ?: doc.getString("vocab_audio_url")
            ?: ""
    }

    suspend fun isVocabularySaved(vocabId: String): Result<Boolean> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))

            val existingVocab = firestore.collection("UserVocabulary")
                .whereEqualTo("userId", userId)
                .whereEqualTo("vocabId", vocabId)
                .get()
                .await()
                .documents

            android.util.Log.d("VocabSave_DEBUG", "Checking if vocabulary '$vocabId' is saved: ${existingVocab.isNotEmpty()}")
            Result.success(existingVocab.isNotEmpty())
        } catch (e: Exception) {
            android.util.Log.e("VocabSave_DEBUG", "Error checking vocabulary: ${e.message}", e)
            Result.failure(Exception("Lỗi kiểm tra từ vựng: ${e.message}"))
        }
    }

    suspend fun saveVocabulary(vocabulary: Vocabulary): Result<String> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))

            val isSaved = isVocabularySaved(vocabulary.vocab_id).getOrNull() ?: false
            if (isSaved) {
                android.util.Log.d("VocabSave_DEBUG", "Vocabulary already saved: ${vocabulary.vocab_id}")
                return Result.failure(Exception("Từ vựng này đã được lưu vào danh sách"))
            }

            val userVocabId = firestore.collection("UserVocabulary").document().id

            val userVocabData = mapOf(
                "userVocabId" to userVocabId,
                "userVocabStatus" to "learning",
                "addedDate" to System.currentTimeMillis(),
                "lastReviewedAt" to 0L,
                "userId" to userId,
                "vocabId" to vocabulary.vocab_id
            )

            firestore.collection("UserVocabulary")
                .document(userVocabId)
                .set(userVocabData)
                .await()

            clearPersonalVocabularyCache()
            android.util.Log.d("VocabSave_DEBUG", "Vocabulary saved to UserVocabulary: $userVocabId")
            Result.success(userVocabId)
        } catch (e: Exception) {
            android.util.Log.e("VocabSave_DEBUG", "Error saving vocabulary: ${e.message}", e)
            Result.failure(Exception("Lỗi lưu từ vựng: ${e.message}"))
        }
    }

    suspend fun saveMultipleVocabulary(vocabularyList: List<Vocabulary>): Result<Int> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))
            var successCount = 0

            vocabularyList.forEach { vocab ->
                try {
                    val newVocab = vocab.copy(userId = userId)
                    firestore.collection("users")
                        .document(userId)
                        .collection("vocabulary")
                        .add(newVocab)
                        .await()
                    successCount++
                } catch (_: Exception) {

                }
            }

            Result.success(successCount)
        } catch (_: Exception) {
            Result.failure(Exception("Lỗi lưu từ vựng"))
        }
    }

    suspend fun getVocabulary(vocabularyId: String): Result<Vocabulary> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))
            val vocab = firestore.collection("users")
                .document(userId)
                .collection("vocabulary")
                .document(vocabularyId)
                .get()
                .await()
                .toObject(Vocabulary::class.java)
                ?: return Result.failure(Exception("Vocabulary not found"))

            Result.success(vocab)
        } catch (_: Exception) {
            Result.failure(Exception("Lỗi lấy từ vựng"))
        }
    }

    suspend fun getAllVocabulary(): Result<List<Vocabulary>> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))
            val vocabList = firestore.collection("users")
                .document(userId)
                .collection("vocabulary")
                .get()
                .await()
                .toObjects(Vocabulary::class.java)

            Result.success(vocabList)
        } catch (_: Exception) {
            Result.failure(Exception("Lỗi lấy danh sách từ vựng"))
        }
    }

    suspend fun getRecentVocabulary(limit: Int = 10): Result<List<Vocabulary>> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))
            val vocabList = firestore.collection("users")
                .document(userId)
                .collection("vocabulary")
                .orderBy("detectedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()
                .toObjects(Vocabulary::class.java)

            Result.success(vocabList)
        } catch (_: Exception) {
            Result.failure(Exception("Lỗi lấy từ vựng gần đây"))
        }
    }

    suspend fun updateVocabulary(vocabulary: Vocabulary): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))
            firestore.collection("users")
                .document(userId)
                .collection("vocabulary")
                .document(vocabulary.id)
                .set(vocabulary)
                .await()

            Result.success(Unit)
        } catch (_: Exception) {
            Result.failure(Exception("Lỗi cập nhật từ vựng"))
        }
    }

    suspend fun deleteVocabulary(vocabularyId: String): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))
            firestore.collection("users")
                .document(userId)
                .collection("vocabulary")
                .document(vocabularyId)
                .delete()
                .await()

            Result.success(Unit)
        } catch (_: Exception) {
            Result.failure(Exception("Lỗi xóa từ vựng"))
        }
    }

    suspend fun getExampleSentences(vocabId: String): Result<List<ExampleSentence>> {
        return try {
            val exampleSentences = firestore.collection("Example_Sentence")
                .whereEqualTo("vocab_id", vocabId)
                .get()
                .await()
                .toObjects(ExampleSentence::class.java)

            Result.success(exampleSentences)
        } catch (e: Exception) {
            Result.failure(Exception("Lỗi lấy ví dụ câu: ${e.message}"))
        }
    }

    suspend fun getVocabularyFromMainCollection(vocabId: String): Result<com.objectvocab.app.data.model.Vocabulary> {
        return try {
            android.util.Log.d("VocabSearch", "getVocabularyFromMainCollection called for: $vocabId")

            val vocab = firestore.collection("Vocabulary")
                .document(vocabId)
                .get()
                .await()
                .toObject(com.objectvocab.app.data.model.Vocabulary::class.java)
                ?: return Result.failure(Exception("Vocabulary not found in main collection"))

            android.util.Log.d("VocabSearch", "Found vocabulary: ${vocab.vocabWordEn}")
            Result.success(vocab)
        } catch (e: Exception) {
            android.util.Log.e("VocabSearch", "Error getting vocabulary: ${e.message}", e)
            Result.failure(Exception("Lỗi lấy từ vựng: ${e.message}"))
        }
    }

    suspend fun getRelatedVocabulary(vocabId: String, relationType: String): Result<List<com.objectvocab.app.data.model.Vocabulary>> {
        return try {
            android.util.Log.d("VocabRelation_DEBUG", "   getRelatedVocabulary called")
            android.util.Log.d("VocabRelation_DEBUG", "   vocabId: $vocabId")
            android.util.Log.d("VocabRelation_DEBUG", "   relationType: $relationType")

            android.util.Log.d("VocabRelation_DEBUG", "Querying Vocabulary_Relation collection...")
            val relations = firestore.collection("Vocabulary_Relation")
                .whereEqualTo("vocab_id", vocabId)
                .whereEqualTo("relation_type", relationType)
                .get()
                .await()
                .toObjects(VocabularyRelation::class.java)

            android.util.Log.d("VocabRelation_DEBUG", "   Found ${relations.size} relations")

            if (relations.isEmpty()) {
                android.util.Log.d("VocabRelation_DEBUG", "No relations found, returning empty list")
                return Result.success(emptyList())
            }

            val relatedVocabularies = relations.map { rel ->
                android.util.Log.d("VocabRelation_DEBUG", "   Adding: ${rel.relatedWordEn}")
                com.objectvocab.app.data.model.Vocabulary(
                    vocabId = rel.relatedWordEn.lowercase().trim(),
                    vocabWordEn = rel.relatedWordEn,
                    vocabVi = "",
                    vocabIPA = "",
                    vocabAudioUrl = "",
                    vocabPartOfSpeech = ""
                )
            }

            android.util.Log.d("VocabRelation_DEBUG", "Returning ${relatedVocabularies.size} related vocabularies")
            Result.success(relatedVocabularies)

        } catch (e: Exception) {
            android.util.Log.e("VocabRelation_DEBUG", "Error in getRelatedVocabulary: ${e.message}", e)
            Result.failure(Exception("Lỗi lấy từ liên quan: ${e.message}"))
        }
    }

    suspend fun getVocabularyByCategory(categoryId: String): List<Vocabulary> {
        return getVocabularyByCategory(categoryId = categoryId, forceRefresh = false)
    }

    private suspend fun getVocabularyByCategoryLegacyUnused(categoryId: String): List<Vocabulary> {
        return try {
            android.util.Log.d("VocabCategory", "🔍 getVocabularyByCategory called for: $categoryId")

            val vocabularyCategoryList = firestore.collection("Vocabulary_Category")
                .whereEqualTo("category_id", categoryId)
                .get()
                .await()
                .toObjects(com.objectvocab.app.data.model.VocabularyCategory::class.java)

            android.util.Log.d("VocabCategory", "   Found ${vocabularyCategoryList.size} vocabulary-category relations")

            if (vocabularyCategoryList.isEmpty()) {
                return emptyList()
            }

            val vocabIds = vocabularyCategoryList.map { it.vocabId }

            val chunkedVocabIds = vocabIds.chunked(10)
            val vocabularyList = mutableListOf<Vocabulary>()

            for (chunk in chunkedVocabIds) {
                try {
                    val vocabs = firestore.collection("Vocabulary")
                        .whereIn("vocab_id", chunk)
                        .get()
                        .await()
                        .documents

                    vocabs.forEach { doc ->
                        val vocab = doc.toObject(com.objectvocab.app.data.model.Vocabulary::class.java)
                        if (vocab != null) {

                            val domainVocab = Vocabulary(
                                vocab_id = vocab.vocabId,
                                englishName = vocab.vocabWordEn,
                                vietnameseName = vocab.vocabVi,
                                pronunciation = vocab.vocabIPA,
                                audioUrl = vocab.vocabAudioUrl,
                                partOfSpeech = vocab.vocabPartOfSpeech
                            )
                            vocabularyList.add(domainVocab)
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("VocabCategory", "Error loading vocabulary chunk: ${e.message}")
                }
            }

            android.util.Log.d("VocabCategory", "Successfully loaded ${vocabularyList.size} vocabularies for category: $categoryId")
            vocabularyList
        } catch (e: Exception) {
            android.util.Log.e("VocabCategory", "Error getting vocabulary by category: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun addVocabularyToUserList(vocabulary: Vocabulary): Result<String> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))

            val isSaved = isVocabularySaved(vocabulary.vocab_id).getOrNull() ?: false
            if (isSaved) {
                android.util.Log.d("VocabSave_DEBUG", "Vocabulary already saved: ${vocabulary.vocab_id}")
                return Result.failure(Exception("Từ vựng này đã được lưu vào danh sách"))
            }

            val userVocabId = firestore.collection("UserVocabulary").document().id

            val userVocabData = mapOf(
                "userVocabId" to userVocabId,
                "userVocabStatus" to "learning",
                "addedDate" to System.currentTimeMillis(),
                "lastReviewedAt" to 0L,
                "userId" to userId,
                "vocabId" to vocabulary.vocab_id
            )

            firestore.collection("UserVocabulary")
                .document(userVocabId)
                .set(userVocabData)
                .await()

            clearPersonalVocabularyCache()
            android.util.Log.d("VocabSave_DEBUG", "Vocabulary saved to UserVocabulary: $userVocabId")
            Result.success(userVocabId)
        } catch (e: Exception) {
            android.util.Log.e("VocabSave_DEBUG", "Error saving vocabulary: ${e.message}", e)
            Result.failure(Exception("Lỗi lưu từ vựng: ${e.message}"))
        }
    }

    suspend fun setVocabularyDifficulty(vocabId: String, difficultyLevel: String): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))

            val userVocabQuery = firestore.collection("UserVocabulary")
                .whereEqualTo("userId", userId)
                .whereEqualTo("vocabId", vocabId)
                .get()
                .await()

            if (userVocabQuery.documents.isNotEmpty()) {

                val docId = userVocabQuery.documents[0].id
                firestore.collection("UserVocabulary")
                    .document(docId)
                    .update(
                        mapOf(
                            "difficultyLevel" to difficultyLevel,
                            "lastReviewedAt" to System.currentTimeMillis()
                        )
                    )
                    .await()

                android.util.Log.d("VocabDifficulty", "Difficulty level updated: $vocabId - $difficultyLevel")
            } else {
                android.util.Log.d("VocabDifficulty", "Vocab $vocabId not in UserVocabulary; skipping auto-insert")
            }

            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("VocabDifficulty", "Error setting difficulty level: ${e.message}", e)
            Result.failure(Exception("Lỗi lưu mức độ nhớ: ${e.message}"))
        }
    }

    suspend fun updateSessionProgressWithDifficulty(
        sessionProgressId: String,
        difficultyLevel: String
    ): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))

            firestore.collection("users")
                .document(userId)
                .collection("learning_session_progress")
                .document(sessionProgressId)
                .update(
                    mapOf(
                        "difficulty" to difficultyLevel,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                .await()

            android.util.Log.d("VocabDifficulty", "Session progress updated with difficulty: $difficultyLevel")
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("VocabDifficulty", "Error updating session progress: ${e.message}", e)
            Result.failure(Exception("Lỗi cập nhật tiến độ: ${e.message}"))
        }
    }

    private var cachedPersonalVocabulary: List<Vocabulary>? = null
    private var cacheTimestamp: Long = 0
    private val CACHE_DURATION = 30_000L

    suspend fun getUserPersonalVocabulary(forceRefresh: Boolean = false): Result<List<Vocabulary>> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not authenticated"))

            val currentTime = System.currentTimeMillis()
            if (!forceRefresh && cachedPersonalVocabulary != null && (currentTime - cacheTimestamp) < CACHE_DURATION) {
                android.util.Log.d("PersonalVocab", "Returning cached vocabulary (${cachedPersonalVocabulary?.size} items)")
                return Result.success(cachedPersonalVocabulary!!)
            }

            android.util.Log.d("PersonalVocab", "Getting personal vocabulary for user: $userId")

            val userVocabList = firestore.collection("UserVocabulary")
                .whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(com.objectvocab.app.data.model.UserVocabulary::class.java)

            android.util.Log.d("PersonalVocab", "   Found ${userVocabList.size} user vocabularies")

            if (userVocabList.isEmpty()) {
                cachedPersonalVocabulary = emptyList()
                cacheTimestamp = currentTime
                return Result.success(emptyList())
            }

            val vocabIds = userVocabList.map { it.vocabId }
            val chunkedVocabIds = vocabIds.chunked(10)

            android.util.Log.d("PersonalVocab", "   Loading ${chunkedVocabIds.size} chunks in parallel...")

            val vocabularyList = withContext(Dispatchers.IO) {
                chunkedVocabIds.map { chunk ->
                    async {
                        try {
                            val vocabs = firestore.collection("Vocabulary")
                                .whereIn("vocab_id", chunk)
                                .get()
                                .await()
                                .documents

                            vocabs.mapNotNull { doc ->
                                val vocab = doc.toObject(com.objectvocab.app.data.model.Vocabulary::class.java)
                                if (vocab != null) {

                                    val audioUrl = vocab.vocabAudioUrl?.takeIf { it.isNotBlank() }
                                        ?: "https://translate.google.com/translate_tts?ie=UTF-8&tl=en&client=tw-ob&q=${
                                            java.net.URLEncoder.encode(vocab.vocabWordEn, "UTF-8")
                                        }"

                                    android.util.Log.d("PersonalVocab", "   Audio URL for ${vocab.vocabWordEn}: $audioUrl")

                                    Vocabulary(
                                        vocab_id = vocab.vocabId,
                                        englishName = vocab.vocabWordEn,
                                        vietnameseName = vocab.vocabVi,
                                        pronunciation = vocab.vocabIPA,
                                        audioUrl = audioUrl,
                                        partOfSpeech = vocab.vocabPartOfSpeech,
                                        createdAt = System.currentTimeMillis()
                                    )
                                } else null
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("PersonalVocab", "Error loading vocabulary chunk: ${e.message}")
                            emptyList<Vocabulary>()
                        }
                    }
                }.awaitAll().flatten()
            }

            android.util.Log.d("PersonalVocab", "Successfully loaded ${vocabularyList.size} personal vocabularies")

            cachedPersonalVocabulary = vocabularyList
            cacheTimestamp = currentTime

            Result.success(vocabularyList)
        } catch (e: Exception) {
            android.util.Log.e("PersonalVocab", "Error getting personal vocabulary: ${e.message}", e)
            Result.failure(Exception("Lỗi lấy từ vựng cá nhân: ${e.message}"))
        }
    }

    fun clearPersonalVocabularyCache() {
        cachedPersonalVocabulary = null
        cacheTimestamp = 0
        android.util.Log.d("PersonalVocab", "Cache cleared")
    }

    suspend fun getVocabularyBatch(vocabIds: List<String>): Result<List<Vocabulary>> {
        return try {
            if (vocabIds.isEmpty()) {
                return Result.success(emptyList())
            }

            android.util.Log.d("VocabBatch", "Getting ${vocabIds.size} vocabularies in batch")

            val vocabs = firestore.collection("Vocabulary")
                .whereIn("vocab_id", vocabIds)
                .get()
                .await()
                .documents

            val vocabularyList = mutableListOf<Vocabulary>()

            vocabs.forEach { doc ->
                val vocab = doc.toObject(com.objectvocab.app.data.model.Vocabulary::class.java)
                if (vocab != null) {
                    val domainVocab = Vocabulary(
                        vocab_id = vocab.vocabId,
                        englishName = vocab.vocabWordEn,
                        vietnameseName = vocab.vocabVi,
                        pronunciation = vocab.vocabIPA,
                        audioUrl = vocab.vocabAudioUrl,
                        partOfSpeech = vocab.vocabPartOfSpeech
                    )
                    vocabularyList.add(domainVocab)
                }
            }

            android.util.Log.d("VocabBatch", "Loaded ${vocabularyList.size} vocabularies")
            Result.success(vocabularyList)
        } catch (e: Exception) {
            android.util.Log.e("VocabBatch", "Error in batch load: ${e.message}", e)
            Result.failure(Exception("Lỗi lấy từ vựng: ${e.message}"))
        }
    }

    private val cachedCategoryVocabulary = mutableMapOf<String, List<Vocabulary>>()
    private val categoryCacheTimestamps = mutableMapOf<String, Long>()
    private val CATEGORY_CACHE_DURATION = 60_000L

    suspend fun getVocabularyByCategory(categoryId: String, forceRefresh: Boolean = false): List<Vocabulary> {
        return try {

            val currentTime = System.currentTimeMillis()
            val cachedData = cachedCategoryVocabulary[categoryId]
            val cacheTime = categoryCacheTimestamps[categoryId] ?: 0L

            if (!forceRefresh && cachedData != null && (currentTime - cacheTime) < CATEGORY_CACHE_DURATION) {
                android.util.Log.d("VocabCategory", "Returning cached vocabulary for $categoryId (${cachedData.size} items)")
                return cachedData
            }

            android.util.Log.d("VocabCategory", "getVocabularyByCategory called for: $categoryId")

            val vocabularyCategoryList = firestore.collection("Vocabulary_Category")
                .whereEqualTo("category_id", categoryId)
                .get()
                .await()
                .toObjects(com.objectvocab.app.data.model.VocabularyCategory::class.java)

            android.util.Log.d("VocabCategory", "   Found ${vocabularyCategoryList.size} vocabulary-category relations")

            if (vocabularyCategoryList.isEmpty()) {
                cachedCategoryVocabulary[categoryId] = emptyList()
                categoryCacheTimestamps[categoryId] = currentTime
                return emptyList()
            }

            val vocabIds = vocabularyCategoryList.map { it.vocabId }
            val chunkedVocabIds = vocabIds.chunked(10)

            android.util.Log.d("VocabCategory", "   Loading ${chunkedVocabIds.size} chunks in parallel...")

            val vocabularyList = withContext(Dispatchers.IO) {
                chunkedVocabIds.map { chunk ->
                    async {
                        try {
                            val vocabs = firestore.collection("Vocabulary")
                                .whereIn("vocab_id", chunk)
                                .get()
                                .await()
                                .documents

                            vocabs.mapNotNull { doc ->
                                val vocab = doc.toObject(com.objectvocab.app.data.model.Vocabulary::class.java)
                                if (vocab != null) {
                                    Vocabulary(
                                        vocab_id = vocab.vocabId,
                                        englishName = vocab.vocabWordEn,
                                        vietnameseName = vocab.vocabVi,
                                        pronunciation = vocab.vocabIPA,
                                        audioUrl = vocab.vocabAudioUrl,
                                        partOfSpeech = vocab.vocabPartOfSpeech
                                    )
                                } else null
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("VocabCategory", "Error loading vocabulary chunk: ${e.message}")
                            emptyList<Vocabulary>()
                        }
                    }
                }.awaitAll().flatten()
            }

            android.util.Log.d("VocabCategory", "Successfully loaded ${vocabularyList.size} vocabularies for category: $categoryId")

            cachedCategoryVocabulary[categoryId] = vocabularyList
            categoryCacheTimestamps[categoryId] = currentTime

            vocabularyList
        } catch (e: Exception) {
            android.util.Log.e("VocabCategory", "Error getting vocabulary by category: ${e.message}", e)
            emptyList()
        }
    }

    fun clearCategoryVocabularyCache(categoryId: String? = null) {
        if (categoryId != null) {
            cachedCategoryVocabulary.remove(categoryId)
            categoryCacheTimestamps.remove(categoryId)
            android.util.Log.d("VocabCategory", "Cache cleared for category: $categoryId")
        } else {
            cachedCategoryVocabulary.clear()
            categoryCacheTimestamps.clear()
            android.util.Log.d("VocabCategory", "All category caches cleared")
        }
    }
}
