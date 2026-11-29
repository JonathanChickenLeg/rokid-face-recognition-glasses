package com.example.rokidfacerecognition

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray

class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    "facial_recognition.db",
    null,
    1
) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE persons (
                person_id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                details TEXT,
                embedding TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        // Add future database migrations here.
    }

    fun addPerson(
        name: String,
        details: String,
        embedding: FloatArray
    ): Long {
        require(name.isNotBlank()) { "Name is required" }
        require(embedding.isNotEmpty()) { "Missing embedding" }

        val embeddingJson = JSONArray()

        embedding.forEach { value ->
            require(value.isFinite()) { "Invalid embedding" }
            embeddingJson.put(value.toDouble())
        }

        val values = ContentValues().apply {
            put("name", name.trim())
            put("details", details.trim())
            put("embedding", embeddingJson.toString())
            put("created_at", System.currentTimeMillis())
        }

        return writableDatabase.insertOrThrow(
            "persons",
            null,
            values
        )
    }

    fun getPersonCount(): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM persons",
            null
        ).use { cursor ->
            cursor.moveToFirst()
            return cursor.getInt(0)
        }
    }
}
