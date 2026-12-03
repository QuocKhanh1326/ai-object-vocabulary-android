package com.objectvocab.app.data.remote.api

import com.objectvocab.app.data.model.Vocabulary
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Headers

interface DictionaryApi {
    @GET("words/{word}")
    suspend fun getWordDetails(
        @Path("word") word: String
    ): Vocabulary

    @GET("words/{word}/examples")
    suspend fun getWordExamples(
        @Path("word") word: String
    ): List<String>

    @GET("words/{word}/related")
    suspend fun getRelatedWords(
        @Path("word") word: String
    ): Map<String, List<String>>
}
