package pl.shooter.app.vision

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector

/** Wykrywa telefony na klatce (model COCO EfficientDet-Lite0, klasa „cell phone"). Działa lokalnie, nic nie wysyła. */
class PhoneDetector(context: Context) : AutoCloseable {
    private val detector: ObjectDetector = ObjectDetector.createFromOptions(
        context,
        ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath(MODEL).build())
            .setRunningMode(RunningMode.IMAGE)
            .setScoreThreshold(0.3f)
            .setMaxResults(5)
            .setCategoryAllowlist(listOf("cell phone"))
            .build(),
    )

    fun detect(bitmap: Bitmap): List<Box> =
        detector.detect(BitmapImageBuilder(bitmap).build()).detections().map {
            val r = it.boundingBox()
            Box(r.left, r.top, r.right, r.bottom)
        }

    override fun close() = detector.close()

    companion object {
        const val MODEL = "efficientdet_lite0.tflite"
    }
}
