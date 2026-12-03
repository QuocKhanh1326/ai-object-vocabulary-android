package com.objectvocab.app.data.model

data class User(
    var userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val userPassword: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val roleId: String = ""
)
