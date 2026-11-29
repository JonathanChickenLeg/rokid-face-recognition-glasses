package com.example.rokidfacerecognition

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.ByteBuffer
import java.nio.ByteOrder

class FaceRecognitionHelper(context: Context) {

    private val environment = OrtEnvironment.getEnvironment()

    private val session: OrtSession

    init {
        val modelBytes = context.assets.open(
            "w600k_mbf.onnx"
        ).use { it.readBytes() }

        session = environment.createSession(modelBytes)
    }

    fun generateEmbedding(bitmap: Bitmap): FloatArray {

        val resized = Bitmap.createScaledBitmap(
            bitmap, 112, 112, true
        )

        val buffer = ByteBuffer.allocateDirect(
            1 * 3 * 112 * 112 * 4
        ).order(ByteOrder.nativeOrder()).asFloatBuffer()

        val pixels = IntArray(112 * 112)

        resized.getPixels(
            pixels, 0, 112, 0, 0, 112, 112
        )

        // Convert RGB pixels into CHW format
        for (channel in 0 until 3) {
            for (pixel in pixels) {

                val value = when (channel) {
                    0 -> Color.red(pixel)
                    1 -> Color.green(pixel)
                    else -> Color.blue(pixel)
                }

                buffer.put((value - 127.5f) / 127.5f)
            }
        }

        buffer.rewind()

        val inputName = session.inputNames.first()

        OnnxTensor.createTensor(
            environment,
            buffer,
            longArrayOf(1, 3, 112, 112)
        ).use { tensor ->

            session.run(
                mapOf(inputName to tensor)
            ).use { results ->

                val output =
                    results[0].value as Array<FloatArray>

                return output[0].copyOf()
            }
        }
    }

    fun close() {
        session.close()
    }
}
