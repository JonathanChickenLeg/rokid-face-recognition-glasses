
package com.example.rokidfacerecognition
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions

class FaceDetectorHelper {

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(
                FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE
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

                val box = faces[0].boundingBox

                val left = box.left.coerceIn(0, bitmap.width)
                val top = box.top.coerceIn(0, bitmap.height)
                val right = box.right.coerceIn(0, bitmap.width)
                val bottom = box.bottom.coerceIn(0, bitmap.height)

                if (right <= left || bottom <= top) {
                    onError(Exception("Invalid face region"))
                    return@addOnSuccessListener
                }

                val croppedFace = Bitmap.createBitmap(
                    bitmap,
                    left,
                    top,
                    right - left,
                    bottom - top
                )

                onResult(croppedFace, faces.size)
            }
            .addOnFailureListener { onError(it) }
    }

    fun close() {
        detector.close()
    }
}
