package com.objectvocab.app.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class ExampleSentence(
    @DocumentId
    var exampleSentenceId: String = "",

    @get:PropertyName("vocab_id")
    @set:PropertyName("vocab_id")
    var vocabId: String = "",

    @get:PropertyName("example_sentence_en")
    @set:PropertyName("example_sentence_en")
    var exampleSentenceEn: String = "",

    @get:PropertyName("example_sentence_vi")
    @set:PropertyName("example_sentence_vi")
    var exampleSentenceVi: String = ""
)
