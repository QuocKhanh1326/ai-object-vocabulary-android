package com.objectvocab.app.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class Category(
    @get:DocumentId
    var documentId: String = "",

    @get:PropertyName("category_id")
    @set:PropertyName("category_id")
    var categoryId: String = "",

    @get:PropertyName("category_name")
    @set:PropertyName("category_name")
    var categoryName: String = "",

    @get:PropertyName("category_description")
    @set:PropertyName("category_description")
    var categoryDescription: String = "",

    @get:PropertyName("category_created_at")
    @set:PropertyName("category_created_at")
    var categoryCreatedAt: Long = System.currentTimeMillis()
)
