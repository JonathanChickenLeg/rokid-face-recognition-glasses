package com.example.rokidfacerecognition

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark

class FaceDetectorHelper {

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(
                FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE
            )
            .setLandmarkMode(
                FaceDetectorOptions.LANDMARK_MODE_ALL
            )
            .build()
    )

    private val targetPoints = listOf(
        PointF(38.2946f, 51.6963f),
        PointF(73.5318f, 51.5014f),
        PointF(56.0252f, 71.7366f),
        PointF(41.5493f, 92.3655f),
        PointF(70.7299f, 92.2041f)
    )

    fun detectFace(
        bitmap: Bitmap,
        onResult: (Bitmap?, Int) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val image = InputImage.fromBitmap(bitmap, 0)

        detector.process(image)
            .addOnSuccessListener { faces ->

                if (faces.size != 1) {
                    onResult(null, faces.size)
                    return@addOnSuccessListener
                }

                val face = faces[0]

                val requiredLandmarks = listOf(
                    FaceLandmark.LEFT_EYE,
                    FaceLandmark.RIGHT_EYE,
                    FaceLandmark.NOSE_BASE,
                    FaceLandmark.MOUTH_LEFT,
                    FaceLandmark.MOUTH_RIGHT
                )

                val points = requiredLandmarks.map {
                    face.getLandmark(it)?.position
                }

                if (points.any { it == null }) {
                    onError(Exception("Missing facial landmarks"))
                    return@addOnSuccessListener
                }

                // Sort eyes and mouth corners by image X position
                val eyes = listOf(points[0]!!, points[1]!!)
                    .sortedBy { it.x }

                val mouth = listOf(points[3]!!, points[4]!!)
                    .sortedBy { it.x }

                val sourcePoints = listOf(
                    eyes[0],
                    eyes[1],
                    points[2]!!,
                    mouth[0],
                    mouth[1]
                )

                try {
                    val matrix = createAlignmentMatrix(
                        sourcePoints,
                        targetPoints
                    )

                    val alignedFace = Bitmap.createBitmap(
                        112, 112, Bitmap.Config.ARGB_8888
                    )

                    val canvas = Canvas(alignedFace)
                    canvas.drawColor(Color.BLACK)

                    canvas.drawBitmap(
                        bitmap,
                        matrix,
                        Paint(Paint.FILTER_BITMAP_FLAG)
                    )

                    onResult(alignedFace, faces.size)

                } catch (error: Exception) {
                    onError(error)
                }
            }
            .addOnFailureListener { onError(it) }
    }

    private fun createAlignmentMatrix(
        source: List<PointF>,
        target: List<PointF>
    ): Matrix {

        require(source.size == 5 && target.size == 5)

        val count = source.size

        val sourceX = source.map { it.x.toDouble() }.average()
        val sourceY = source.map { it.y.toDouble() }.average()

        val targetX = target.map { it.x.toDouble() }.average()
        val targetY = target.map { it.y.toDouble() }.average()

        var numeratorA = 0.0
        var numeratorB = 0.0
        var denominator = 0.0

        for (i in 0 until count) {
            val x = source[i].x - sourceX
            val y = source[i].y - sourceY

            val u = target[i].x - targetX
            val v = target[i].y - targetY

            numeratorA += x * u + y * v
            numeratorB += x * v - y * u

            denominator += x * x + y * y
        }

        require(denominator > 0.0) {
            "Invalid landmark positions"
        }

        val a = numeratorA / denominator
        val b = numeratorB / denominator

        val tx = targetX - a * sourceX + b * sourceY
        val ty = targetY - b * sourceX - a * sourceY

        return Matrix().apply {
            setValues(
                floatArrayOf(
                    a.toFloat(), (-b).toFloat(), tx.toFloat(),
                    b.toFloat(), a.toFloat(), ty.toFloat(),
                    0f, 0f, 1f
                )
            )
        }
    }

    fun close() {
        detector.close()
    }
}
