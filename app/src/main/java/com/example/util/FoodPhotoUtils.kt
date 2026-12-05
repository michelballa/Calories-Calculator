package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object FoodPhotoUtils {
    private const val TAG = "FoodPhotoUtils"
    private const val PHOTOS_DIR = "food_photos"
    private const val STALE_TEMP_PHOTO_MS = 60L * 60L * 1000L

    fun createTempPhotoUri(context: Context): Uri {
        val dir = File(context.cacheDir, PHOTOS_DIR).apply {
            if (!exists()) mkdirs()
        }
        val cutoff = System.currentTimeMillis() - STALE_TEMP_PHOTO_MS
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                file.delete()
            }
        }
        val photoFile = File(dir, "meal_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    fun decodeScaledBitmap(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 1024
    ): Bitmap? {
        val safeMaxDim = maxDimensionPx.coerceAtLeast(128)
        return decodeViaBitmapFactory(context, uri, safeMaxDim)
            ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                decodeViaImageDecoder(context, uri, safeMaxDim)
            } else {
                null
            }
    }

    private fun decodeViaBitmapFactory(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int
    ): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val openedBoundsStream = context.contentResolver.openInputStream(uri)?.use { input ->
                // Note: decodeStream returns null when inJustDecodeBounds=true; do not treat null as stream failure.
                BitmapFactory.decodeStream(input, null, bounds)
                true
            } ?: false

            if (!openedBoundsStream || bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null
            }

            var inSampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / inSampleSize > maxDimensionPx * 2) {
                inSampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampled = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return null

            val oriented = applyExifOrientation(context, uri, sampled)
            val scaled = scaleDownIfNeeded(oriented, maxDimensionPx)
            ensureSoftwareArgb8888(scaled)
        } catch (e: Exception) {
            Log.e(TAG, "BitmapFactory failed to decode food photo from URI: $uri", e)
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeViaImageDecoder(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int
    ): Bitmap? {
        return try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                val longest = max(width, height)
                if (longest > maxDimensionPx && longest > 0) {
                    val scale = maxDimensionPx.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (width * scale).roundToInt().coerceAtLeast(1),
                        (height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
            ensureSoftwareArgb8888(scaleDownIfNeeded(decoded, maxDimensionPx))
        } catch (e: Exception) {
            Log.e(TAG, "ImageDecoder failed to decode food photo from URI: $uri", e)
            null
        }
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val matrix = readExifTransformMatrix(context, uri) ?: return bitmap
        return try {
            val transformed = Bitmap.createBitmap(
                bitmap,
                0,
                0,
                bitmap.width,
                bitmap.height,
                matrix,
                true
            )
            if (transformed !== bitmap) {
                bitmap.recycle()
            }
            transformed
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimensionPx: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDimensionPx || maxSide <= 0) {
            return bitmap
        }
        val scale = maxDimensionPx.toFloat() / maxSide.toFloat()
        val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled !== bitmap) {
            bitmap.recycle()
        }
        return scaled
    }

    private fun ensureSoftwareArgb8888(bitmap: Bitmap): Bitmap {
        if (bitmap.config == Bitmap.Config.ARGB_8888) {
            return bitmap
        }
        val copied = bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return bitmap
        if (copied !== bitmap) {
            bitmap.recycle()
        }
        return copied
    }

    private fun readExifTransformMatrix(context: Context, uri: Uri): Matrix? {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            Matrix().apply {
                when (orientation) {
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
                    ExifInterface.ORIENTATION_TRANSPOSE -> {
                        setRotate(90f)
                        postScale(-1f, 1f)
                    }
                    ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
                    ExifInterface.ORIENTATION_TRANSVERSE -> {
                        setRotate(-90f)
                        postScale(-1f, 1f)
                    }
                    ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(270f)
                    else -> return null
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
