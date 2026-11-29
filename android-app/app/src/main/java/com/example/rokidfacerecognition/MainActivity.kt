package com.example.rokidfacerecognition

import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {

    private val faceDetector = FaceDetectorHelper()
    private lateinit var resultText: TextView

    private val imagePicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->

        if (uri == null) return@registerForActivityResult

        try {
            val bitmap = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            }

            if (bitmap == null) {
                resultText.text = "Unable to open image"
                return@registerForActivityResult
            }

            resultText.text = "Detecting face..."

            faceDetector.detectFace(
                bitmap,
                onResult = { croppedFace, count ->

                    if (croppedFace == null) {
                        resultText.text =
                            "Expected 1 face, detected: $count"
                    } else {
                        resultText.text = "Generating embedding..."

                        Thread {
                            try {
                                val helper =
                                    FaceRecognitionHelper(this)

                                val embedding = try {
                                    helper.generateEmbedding(croppedFace)
                                } finally {
                                    helper.close()
                                }

                                Log.d(
                                    "FaceRecognition",
                                    "Embedding size: ${embedding.size}"
                                )

                                Log.d(
                                    "FaceRecognition",
                                    "First values: ${embedding.take(5)}"
                                )

                                runOnUiThread {
                                    resultText.text =
                                        "Embedding generated!\n" +
                                                "Values: ${embedding.size}"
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

        resultText = findViewById(R.id.resultText)

        findViewById<Button>(R.id.selectImageButton)
            .setOnClickListener {
                imagePicker.launch("image/*")
            }
    }

    override fun onDestroy() {
        super.onDestroy()
        faceDetector.close()
    }
}
