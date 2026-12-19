package com.christech.airtouch.vision

import android.graphics.Bitmap
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.CLAHE
import org.opencv.imgproc.Imgproc

/**
 * Lightweight OpenCV frame preprocessor for low-light front-camera enhancement.
 * Reuses Mat buffers to minimize heap allocations on 2 GB RAM / ARMv7 devices.
 */
class OpenCvPreprocessor {

    @Volatile
    var isInitialized: Boolean = false
        private set

    private var rgbaMat: Mat? = null
    private var labMat: Mat? = null
    private var labChannels: MutableList<Mat>? = null
    private var clahe: CLAHE? = null

    fun initialize(): Boolean {
        if (isInitialized) return true
        return try {
            isInitialized = OpenCVLoader.initLocal()
            if (isInitialized) {
                clahe = Imgproc.createCLAHE(2.0, Size(8.0, 8.0))
            }
            isInitialized
        } catch (_: Throwable) {
            isInitialized = false
            false
        }
    }

    /**
     * Enhances contrast in-place on [bitmap] using CLAHE on the Lab luminance channel.
     * Safe no-op if OpenCV is not initialized.
     */
    fun enhanceInPlace(bitmap: Bitmap) {
        if (!isInitialized) return
        val claheInstance = clahe ?: return

        val rgba = rgbaMat ?: Mat().also { rgbaMat = it }
        val lab = labMat ?: Mat().also { labMat = it }
        val channels = labChannels ?: mutableListOf<Mat>().also { labChannels = it }

        Utils.bitmapToMat(bitmap, rgba)
        Imgproc.cvtColor(rgba, lab, Imgproc.COLOR_RGBA2RGB)
        Imgproc.cvtColor(lab, lab, Imgproc.COLOR_RGB2Lab)

        channels.clear()
        Core.split(lab, channels)
        if (channels.isNotEmpty()) {
            claheInstance.apply(channels[0], channels[0])
            Core.merge(channels, lab)
            Imgproc.cvtColor(lab, lab, Imgproc.COLOR_Lab2RGB)
            Imgproc.cvtColor(lab, rgba, Imgproc.COLOR_RGB2RGBA)
            Utils.matToBitmap(rgba, bitmap)
        }
        channels.forEach { it.release() }
        channels.clear()
    }

    fun release() {
        rgbaMat?.release()
        rgbaMat = null
        labMat?.release()
        labMat = null
        labChannels?.forEach { it.release() }
        labChannels = null
        clahe = null
        isInitialized = false
    }
}
