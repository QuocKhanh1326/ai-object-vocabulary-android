package com.objectvocab.app.data.repository

import com.objectvocab.app.data.model.Category
import com.objectvocab.app.data.model.VocabularyCategory
import com.objectvocab.app.data.remote.firebase.FirebaseCategoryService
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepository @Inject constructor(
    private val categoryService: FirebaseCategoryService
) {
    suspend fun getAllCategories(): List<Category> {
        return categoryService.getAllCategories()
    }

    suspend fun getCategoryById(categoryId: String): Category? {
        return categoryService.getCategoryById(categoryId)
    }

    suspend fun createCategory(category: Category) {
        categoryService.createCategory(category)
    }

    suspend fun updateCategory(category: Category) {
        categoryService.updateCategory(category)
    }

    suspend fun deleteCategory(categoryId: String) {
        categoryService.deleteCategory(categoryId)
    }

    suspend fun getVocabularyCountForCategory(categoryId: String): Int {
        return categoryService.getVocabularyCountForCategory(categoryId)
    }

    suspend fun getAllVocabularyCategories(): List<VocabularyCategory> {
        return categoryService.getAllVocabularyCategories()
    }
}
