package com.objectvocab.app.data.model

import com.google.firebase.firestore.PropertyName

data class Vocabulary(
    @get:PropertyName("vocab_id") @set:PropertyName("vocab_id")
    var vocabId: String = "",

    @get:PropertyName("vocab_word_en") @set:PropertyName("vocab_word_en")
    var vocabWordEn: String = "",

    @get:PropertyName("vocab_vi") @set:PropertyName("vocab_vi")
    var vocabVi: String = "",

    @get:PropertyName("vocab_ipa") @set:PropertyName("vocab_ipa")
    var vocabIPA: String = "",

    @get:PropertyName("vocab_audio_url") @set:PropertyName("vocab_audio_url")
    var vocabAudioUrl: String = "",

    @get:PropertyName("vocab_created_at") @set:PropertyName("vocab_created_at")
    var vocabCreatedAt: Long = System.currentTimeMillis(),

    @get:PropertyName("vocab_part_of_speech") @set:PropertyName("vocab_part_of_speech")
    var vocabPartOfSpeech: String = ""
)
