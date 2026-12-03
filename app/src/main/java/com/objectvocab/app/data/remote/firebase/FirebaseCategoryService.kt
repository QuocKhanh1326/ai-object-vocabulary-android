package com.objectvocab.app.data.remote.firebase

import com.objectvocab.app.data.model.Category
import com.objectvocab.app.data.model.VocabularyCategory
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseCategoryService @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val categoryCollection = firestore.collection("Category")
    private val vocabularyCategoryCollection = firestore.collection("Vocabulary_Category")

    suspend fun createCategory(category: Category) {
        categoryCollection.document(category.categoryId).set(category).await()
    }

    suspend fun getAllCategories(): List<Category> {
        return try {
            val snapshot = categoryCollection.get().await()
            val result = snapshot.documents.mapNotNull { doc ->
                try {
                    val cat = doc.toObject(Category::class.java)
                    if (cat == null) {
                        android.util.Log.d("FirebaseCategoryService", "Doc ${doc.id} mapped to null, raw=${doc.data}")
                        null
                    } else {

                        if (cat.categoryName.isBlank()) {
                            val candidateKeys = listOf(
                                "category_name",
                                "categoryName",
                                "name",
                                "title",
                                "category_title",
                                "categoryName_vi",
                                "categoryName_en"
                            )
                            val rawName = candidateKeys.mapNotNull { k -> doc.getString(k) }.firstOrNull { !it.isNullOrBlank() }
                            android.util.Log.d("FirebaseCategoryService", "Doc ${doc.id} has empty categoryName; rawName=$rawName; rawData=${doc.data}")
                            if (!rawName.isNullOrBlank()) {
                                cat.categoryName = rawName
                            }
                        }

                        if (cat.categoryId.isBlank()) {
                            val rawId = doc.getString("category_id") ?: doc.id
                            cat.categoryId = rawId
                        }

                        cat
                    }
                } catch (e: Exception) {
                    android.util.Log.e("FirebaseCategoryService", "Error mapping doc ${doc.id}", e)
                    null
                }
            }
            result
        } catch (e: Exception) {
            android.util.Log.e("FirebaseCategoryService", "Error getting all categories", e)
            emptyList()
        }
    }

    suspend fun getCategoryById(categoryId: String): Category? {
        return categoryCollection.document(categoryId).get().await().toObject(Category::class.java)
    }

    suspend fun updateCategory(category: Category) {
        categoryCollection.document(category.categoryId).set(category).await()
    }

    suspend fun deleteCategory(categoryId: String) {
        categoryCollection.document(categoryId).delete().await()
    }

    suspend fun getVocabularyCountForCategory(categoryId: String): Int {
        return try {
            val querySnapshot = vocabularyCategoryCollection
                .whereEqualTo("category_id", categoryId)
                .get()
                .await()
            querySnapshot.size()
        } catch (e: Exception) {
            android.util.Log.e("FirebaseCategoryService", "Error getting vocabulary count for category $categoryId", e)
            0
        }
    }

    suspend fun getAllVocabularyCategories(): List<VocabularyCategory> {
        return try {
            vocabularyCategoryCollection.get().await().toObjects(VocabularyCategory::class.java)
        } catch (e: Exception) {
            android.util.Log.e("FirebaseCategoryService", "Error getting all vocabulary categories", e)
            emptyList()
        }
    }
}
