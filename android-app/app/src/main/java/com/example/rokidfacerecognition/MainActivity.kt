package com.example.rokidfacerecognition

import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {

    private val faceDetector = FaceDetectorHelper()

    private lateinit var database: DatabaseHelper
    private lateinit var resultText: TextView
    private lateinit var nameInput: EditText
    private lateinit var detailsInput: EditText
    private lateinit var saveButton: Button

    private var currentEmbedding: FloatArray? = null

    private var recognitionMode = false
    private val imagePicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->

        if (uri == null) return@registerForActivityResult
        val shouldRecognise = recognitionMode

        currentEmbedding = null
        saveButton.isEnabled = false
        resultText.text = "Detecting face..."

        try {
            val bitmap = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            }

            if (bitmap == null) {
                resultText.text = "Unable to open image"
                return@registerForActivityResult
            }

            faceDetector.detectFace(
                bitmap,
                onResult = { alignedFace, count ->

                    if (alignedFace == null) {
                        resultText.text =
                            "Expected 1 face, detected: $count"
                    } else {
                        resultText.text = "Generating embedding..."

                        Thread {
                            try {
                                val helper =
                                    FaceRecognitionHelper(this)

                                val embedding = try {
                                    helper.generateEmbedding(alignedFace)
                                } finally {
                                    helper.close()
                                }

                                Log.d(
                                    "FaceRecognition",
                                    "Embedding size: ${embedding.size}"
                                )

                                if (shouldRecognise) {

                                    val persons = database.getAllPersons()

                                    val closest = FaceMatcher.findClosest(
                                        embedding,
                                        persons
                                    )

                                    // Experimental threshold only.
                                    // Must be calibrated before real-world use.
                                    val threshold = 0.55f

                                    val result = when {
                                        persons.isEmpty() ->
                                            "No registered persons found."

                                        closest == null ->
                                            "No compatible embeddings found."

                                        closest.similarity < threshold ->
                                            "Unknown person\n" +
                                                    "Highest similarity: %.3f".format(
                                                        closest.similarity
                                                    )

                                        else ->
                                            "Possible match (unverified)\n" +
                                                    "Name: ${closest.person.name}\n" +
                                                    "Details: ${closest.person.details}\n" +
                                                    "Similarity: %.3f".format(
                                                        closest.similarity
                                                    )
                                    }

                                    runOnUiThread {
                                        resultText.text = result
                                    }

                                } else {

                                    runOnUiThread {
                                        currentEmbedding = embedding
                                        saveButton.isEnabled = true
                                        resultText.text =
                                            "Embedding generated!\n" + "Values: ${embedding.size}"
                                    }
                                }
                            } catch (error: Exception) {
                                Log.e(
                                    "FaceRecognition",
                                    "Inference failed",
                                    error
                                )

                                runOnUiThread {
                                    resultText.text =
                                        "Error: ${error.message}"
                                }
                            }
                        }.start()
                    }
                },
                onError = { error ->
                    resultText.text = "Error: ${error.message}"
                }
            )

        } catch (error: Exception) {
            resultText.text = "Error: ${error.message}"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        database = DatabaseHelper(this)

        resultText = findViewById(R.id.resultText)
        nameInput = findViewById(R.id.nameInput)
        detailsInput = findViewById(R.id.detailsInput)
        saveButton = findViewById(R.id.savePersonButton)

        findViewById<Button>(R.id.selectImageButton)
            .setOnClickListener {
                recognitionMode = false
                imagePicker.launch("image/*")
            }

        findViewById<Button>(R.id.recogniseButton)
            .setOnClickListener {
                recognitionMode = true
                imagePicker.launch("image/*")
            }

        saveButton.setOnClickListener {
            savePerson()
        }
    }

    private fun savePerson() {
        val name = nameInput.text.toString().trim()
        val details = detailsInput.text.toString().trim()
        val embedding = currentEmbedding

        if (name.isEmpty()) {
            resultText.text = "Please enter a name"
            return
        }

        if (embedding == null) {
            resultText.text = "Please select a face image"
            return
        }

        saveButton.isEnabled = false
        resultText.text = "Saving person..."

        Thread {
            try {
                val personId = database.addPerson(
                    name,
                    details,
                    embedding
                )

                val total = database.getPersonCount()

                runOnUiThread {
                    resultText.text =
                        "Person registered successfully!\n" +
                                "Person ID: $personId\n" +
                                "Total registered: $total"

                    currentEmbedding = null
                    nameInput.text.clear()
                    detailsInput.text.clear()
                }

            } catch (error: Exception) {
                Log.e("Database", "Save failed", error)

                runOnUiThread {
                    resultText.text =
                        "Save failed: ${error.message}"
                    saveButton.isEnabled = true
                }
            }
        }.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        faceDetector.close()
        database.close()
    }
}