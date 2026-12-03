package com.objectvocab.app.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class VocabularyCategory(
    @get:DocumentId
    var vocabCategoryId: String = "",

    @get:PropertyName("vocab_id")
    @set:PropertyName("vocab_id")
    var vocabId: String = "",

    @get:PropertyName("category_id")
    @set:PropertyName("category_id")
    var categoryId: String = ""
)
