package com.example.rokidfacerecognition

import android.graphics.BitmapFactory
import android.os.Bundle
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

            resultText.text = "Detecting..."

            faceDetector.detectFace(
                bitmap,
                onResult = { count ->
                    resultText.text = "Faces detected: $count"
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
