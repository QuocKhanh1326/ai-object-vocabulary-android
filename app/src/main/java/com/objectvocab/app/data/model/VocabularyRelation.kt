package com.objectvocab.app.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class VocabularyRelation(
    @DocumentId
    var relationId: String = "",

    @get:PropertyName("vocab_id")
    @set:PropertyName("vocab_id")
    var vocabId: String = "",

    @get:PropertyName("relation_type")
    @set:PropertyName("relation_type")
    var relationType: String = "",

    @get:PropertyName("related_word_en")
    @set:PropertyName("related_word_en")
    var relatedWordEn: String = ""
)
