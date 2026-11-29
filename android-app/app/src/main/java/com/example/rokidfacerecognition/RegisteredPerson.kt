package com.example.rokidfacerecognition

data class RegisteredPerson(
    val id: Long,
    val name: String,
    val details: String,
    val embedding: FloatArray
)
