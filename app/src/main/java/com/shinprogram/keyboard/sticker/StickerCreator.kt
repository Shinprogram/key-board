package com.shinprogram.keyboard.sticker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Removes the background from a user-supplied photo using ML Kit's
 * Selfie Segmentation (single-image mode, fully offline).
 *
 * Falls back to a simple luminance threshold if segmentation fails or returns
 * an unusable mask -- this keeps the feature working in degraded scenarios
 * (e.g. when ML Kit's downloadable model is missing on a brand-new device).
 *
 * Output: an ARGB_8888 bitmap with a transparent background and the subject
 * pixels copied through.
 */
object StickerCreator {

    suspend fun createSticker(context: Context, source: Uri): Bitmap = withContext(Dispatchers.Default) {
        val src = decodeBitmap(context, source) ?: error("Could not decode image")
        val masked = try {
            applySelfieMask(src)
        } catch (_: Throwable) {
            applyLuminanceFallback(src)
        }
        masked
    }

    private fun decodeBitmap(context: Context, uri: Uri): Bitmap? {
        val opts = BitmapFactory.Options().apply { inMutable = true }
        return context.contentResolver.openInputStream(uri).use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        }
    }

    private suspend fun applySelfieMask(src: Bitmap): Bitmap {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
        val segmenter = Segmentation.getClient(options)
        return suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(src, 0)
            segmenter.process(image)
                .addOnSuccessListener { result ->
                    try {
                        val mask: ByteBuffer = result.buffer
                        val out = compose(src, mask, result.width, result.height)
                        cont.resume(out)
                    } catch (t: Throwable) {
                        cont.resumeWithException(t)
                    } finally {
                        segmenter.close()
                    }
                }
                .addOnFailureListener {
                    segmenter.close()
                    cont.resumeWithException(it)
                }
            cont.invokeOnCancellation { segmenter.close() }
        }
    }

    private fun compose(src: Bitmap, mask: ByteBuffer, mw: Int, mh: Int): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(src.width * src.height)
        src.getPixels(pixels, 0, src.width, 0, 0, src.width, src.height)

        // mask buffer is FloatBuffer-as-bytes, 4 bytes per pixel.
        val sx = mw.toFloat() / src.width
        val sy = mh.toFloat() / src.height
        val mb = mask.duplicate().asFloatBuffer()
        for (y in 0 until src.height) {
            val my = (y * sy).toInt().coerceIn(0, mh - 1)
            for (x in 0 until src.width) {
                val mx = (x * sx).toInt().coerceIn(0, mw - 1)
                val confidence = mb.get(my * mw + mx)
                val alpha = (confidence * 255).toInt().coerceIn(0, 255)
                val p = pixels[y * src.width + x]
                pixels[y * src.width + x] = Color.argb(
                    alpha,
                    Color.red(p), Color.green(p), Color.blue(p)
                )
            }
        }
        out.setPixels(pixels, 0, src.width, 0, 0, src.width, src.height)
        return out
    }

    /**
     * Mask extraction fallback: keep every pixel that meaningfully differs
     * from the dominant border colour. Crude but better than nothing.
     */
    private fun applyLuminanceFallback(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(src.width * src.height)
        src.getPixels(pixels, 0, src.width, 0, 0, src.width, src.height)
        val bg = pixels[0]
        val br = Color.red(bg); val bgG = Color.green(bg); val bb = Color.blue(bg)
        for (i in pixels.indices) {
            val p = pixels[i]
            val dr = Color.red(p) - br
            val dg = Color.green(p) - bgG
            val db = Color.blue(p) - bb
            val dist2 = dr * dr + dg * dg + db * db
            if (dist2 < 20 * 20) {
                pixels[i] = 0 // transparent
            }
        }
        out.setPixels(pixels, 0, src.width, 0, 0, src.width, src.height)
        return out
    }
}
