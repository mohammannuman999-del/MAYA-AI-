package com.example.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.Image
import androidx.camera.core.ImageProxy
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.roundToInt

object CameraImageUtils {
    fun imageProxyToJpegBytes(
        imageProxy: ImageProxy,
        maxDimension: Int = 1024,
        quality: Int = 82,
    ): ByteArray? {
        return try {
            val bitmap = imageProxy.toBitmap()
            val rotation = imageProxy.imageInfo.rotationDegrees
            val oriented = if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
                    if (it !== bitmap) bitmap.recycle()
                }
            } else {
                bitmap
            }
            compressDownscaledJpeg(oriented, maxDimension, quality)
        } catch (_: Throwable) {
            null
        }
    }

    fun rgbaImageToJpegBytes(
        image: Image,
        maxDimension: Int = 1024,
        quality: Int = 80,
    ): ByteArray? {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer: ByteBuffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * image.width
        val bitmapWidth = image.width + (rowPadding / pixelStride.coerceAtLeast(1))
        val rawBitmap = Bitmap.createBitmap(bitmapWidth, image.height, Bitmap.Config.ARGB_8888)
        rawBitmap.copyPixelsFromBuffer(buffer)
        val cropped = if (bitmapWidth != image.width) {
            Bitmap.createBitmap(rawBitmap, 0, 0, image.width, image.height).also {
                rawBitmap.recycle()
            }
        } else {
            rawBitmap
        }
        return compressDownscaledJpeg(cropped, maxDimension, quality)
    }

    fun compressDownscaledJpeg(
        bitmap: Bitmap,
        maxDimension: Int = 1024,
        quality: Int = 82,
    ): ByteArray {
        val currentMax = max(bitmap.width, bitmap.height)
        val scaled = if (currentMax > maxDimension && currentMax > 0) {
            val scale = maxDimension.toFloat() / currentMax.toFloat()
            val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true).also {
                if (it !== bitmap) bitmap.recycle()
            }
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 95), out)
        scaled.recycle()
        return out.toByteArray()
    }

    fun decodeThumbnail(jpegBytes: ByteArray): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, opts)
        }.getOrNull()
    }
}
