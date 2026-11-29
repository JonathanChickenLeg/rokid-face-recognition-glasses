package com.example.rokidfacerecognition

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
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

                val leftEye = face.getLandmark(
                    FaceLandmark.LEFT_EYE
                )?.position

                val rightEye = face.getLandmark(
                    FaceLandmark.RIGHT_EYE
                )?.position

                if (leftEye == null || rightEye == null) {
                    onError(Exception("Could not detect both eyes"))
                    return@addOnSuccessListener
                }

                // Order eye points from image-left to image-right
                val eyes = listOf(leftEye, rightEye)
                    .sortedBy { it.x }

                val source = floatArrayOf(
                    eyes[0].x, eyes[0].y,
                    eyes[1].x, eyes[1].y
                )

                // Target eye positions in a 112x112 image
                val destination = floatArrayOf(
                    38.3f, 51.7f,
                    73.5f, 51.7f
                )

                val matrix = Matrix()

                val valid = matrix.setPolyToPoly(
                    source, 0,
                    destination, 0,
                    2
                )

                if (!valid) {
                    onError(Exception("Face alignment failed"))
                    return@addOnSuccessListener
                }

                val alignedFace = Bitmap.createBitmap(
                    112, 112, Bitmap.Config.ARGB_8888
                )

                Canvas(alignedFace).drawBitmap(
                    bitmap,
                    matrix,
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )

                onResult(alignedFace, faces.size)
            }
            .addOnFailureListener { onError(it) }
    }

    fun close() {
        detector.close()
    }
}
