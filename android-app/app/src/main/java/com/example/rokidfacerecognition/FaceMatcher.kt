package com.example.rokidfacerecognition

import kotlin.math.sqrt

object FaceMatcher {

    data class MatchResult(
        val person: RegisteredPerson,
        val similarity: Float
    )

    fun cosineSimilarity(
        first: FloatArray,
        second: FloatArray
    ): Float {
        require(first.size == second.size && first.isNotEmpty())

        var dot = 0.0
        var normA = 0.0
        var normB = 0.0

        for (i in first.indices) {
            dot += first[i] * second[i]
            normA += first[i] * first[i]
            normB += second[i] * second[i]
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0f
        }

        return (dot / (sqrt(normA) * sqrt(normB)))
            .toFloat()
    }

    fun findClosest(
        embedding: FloatArray,
        persons: List<RegisteredPerson>
    ): MatchResult? {

        return persons
            .filter { it.embedding.size == embedding.size }
            .map { person ->
                MatchResult(
                    person,
                    cosineSimilarity(embedding, person.embedding)
                )
            }
            .maxByOrNull { it.similarity }
    }
}