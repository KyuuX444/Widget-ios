package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object BitmapOptimizer {

    // Allocate 1/16th of available heap for widget bitmap LRU cache to stay lightweight
    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSizeKb = max(4 * 1024, maxMemoryKb / 16)

    private val bitmapCache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    fun clearCache() {
        bitmapCache.evictAll()
    }

    /**
     * Copies and downsamples a user-picked Uri into the app's private local storage directory
     * so the photo remains permanently available offline and independent of temporary picker grants.
     */
    suspend fun copyAndDownsampleUriToFile(
        context: Context,
        sourceUri: Uri,
        destFile: File,
        maxDimensionPx: Int = 1440
    ): Pair<Int, Int>? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            resolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOptions)
            }
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return@withContext null
            }

            val sampleSize = calculateInSampleSize(
                boundsOptions.outWidth,
                boundsOptions.outHeight,
                maxDimensionPx,
                maxDimensionPx
            )

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val decoded = resolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            } ?: return@withContext null

            val finalBitmap = scaleDownIfNeeded(decoded, maxDimensionPx)
            destFile.parentFile?.mkdirs()
            FileOutputStream(destFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.flush()
            }
            val dims = finalBitmap.width to finalBitmap.height
            if (finalBitmap !== decoded) {
                finalBitmap.recycle()
            }
            decoded.recycle()
            dims
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Copies a drawable resource into a local file on first launch for starter album seeding.
     */
    suspend fun copyDrawableToFile(
        context: Context,
        drawableResId: Int,
        destFile: File,
        maxDimensionPx: Int = 1280
    ): Pair<Int, Int>? = withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeResource(context.resources, drawableResId, boundsOptions)
            val sampleSize = calculateInSampleSize(
                boundsOptions.outWidth,
                boundsOptions.outHeight,
                maxDimensionPx,
                maxDimensionPx
            )
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeResource(context.resources, drawableResId, decodeOptions)
                ?: return@withContext null
            val finalBitmap = scaleDownIfNeeded(decoded, maxDimensionPx)
            destFile.parentFile?.mkdirs()
            FileOutputStream(destFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.flush()
            }
            val dims = finalBitmap.width to finalBitmap.height
            if (finalBitmap !== decoded) {
                finalBitmap.recycle()
            }
            decoded.recycle()
            dims
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Renders a ready-to-display widget Bitmap tailored to the exact widget aspect ratio,
     * scale mode (Fill / Fit), crop alignment (Center / Top / Bottom), and corner radius.
     */
    suspend fun renderWidgetBitmap(
        context: Context,
        localFilePath: String,
        targetWidthPx: Int,
        targetHeightPx: Int,
        cornerRadiusDp: Int,
        scaleMode: ImageScaleMode,
        cropAlignment: ImageCropAlignment
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(localFilePath)
        if (!file.exists() || !file.canRead()) {
            return@withContext null
        }

        val safeWidth = targetWidthPx.coerceIn(160, 1024)
        val safeHeight = targetHeightPx.coerceIn(160, 1024)
        val density = context.resources.displayMetrics.density
        val cornerRadiusPx = (cornerRadiusDp * density).coerceAtLeast(0f)

        val cacheKey = "${file.absolutePath}_${file.lastModified()}_${safeWidth}x${safeHeight}_${cornerRadiusDp}_${scaleMode.name}_${cropAlignment.name}"
        bitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }

        try {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return@withContext null
            }

            val sampleSize = calculateInSampleSize(
                boundsOptions.outWidth,
                boundsOptions.outHeight,
                safeWidth,
                safeHeight
            )
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val sourceBitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
                ?: return@withContext null

            val output = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val rectF = RectF(0f, 0f, safeWidth.toFloat(), safeHeight.toFloat())

            val srcW = sourceBitmap.width.toFloat()
            val srcH = sourceBitmap.height.toFloat()
            val dstW = safeWidth.toFloat()
            val dstH = safeHeight.toFloat()

            when (scaleMode) {
                ImageScaleMode.FILL -> {
                    val scale = max(dstW / srcW, dstH / srcH)
                    val scaledW = srcW * scale
                    val scaledH = srcH * scale
                    val dx = (dstW - scaledW) * 0.5f
                    val dy = when (cropAlignment) {
                        ImageCropAlignment.TOP -> 0f
                        ImageCropAlignment.CENTER -> (dstH - scaledH) * 0.5f
                        ImageCropAlignment.BOTTOM -> dstH - scaledH
                    }

                    val shaderMatrix = Matrix().apply {
                        setScale(scale, scale)
                        postTranslate(dx.roundToInt().toFloat(), dy.roundToInt().toFloat())
                    }
                    val shader = BitmapShader(sourceBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                        setLocalMatrix(shaderMatrix)
                    }
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        this.shader = shader
                    }
                    canvas.drawRoundRect(rectF, cornerRadiusPx, cornerRadiusPx, paint)
                }

                ImageScaleMode.FIT -> {
                    // Draw a sleek dark iOS matte frame background with rounded corners first
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#18181A")
                    }
                    canvas.drawRoundRect(rectF, cornerRadiusPx, cornerRadiusPx, bgPaint)

                    // Fit the entire photo inside with subtle padding
                    val scale = min(dstW / srcW, dstH / srcH)
                    val scaledW = srcW * scale
                    val scaledH = srcH * scale
                    val dx = (dstW - scaledW) * 0.5f
                    val dy = (dstH - scaledH) * 0.5f

                    val shaderMatrix = Matrix().apply {
                        setScale(scale, scale)
                        postTranslate(dx, dy)
                    }
                    val shader = BitmapShader(sourceBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                        setLocalMatrix(shaderMatrix)
                    }
                    val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        this.shader = shader
                    }
                    val photoRect = RectF(
                        dx.coerceAtLeast(0f),
                        dy.coerceAtLeast(0f),
                        (dx + scaledW).coerceAtMost(dstW),
                        (dy + scaledH).coerceAtMost(dstH)
                    )
                    val innerCorner = (cornerRadiusPx * 0.75f).coerceAtLeast(8f)
                    canvas.drawRoundRect(photoRect, innerCorner, innerCorner, photoPaint)
                }
            }

            sourceBitmap.recycle()
            bitmapCache.put(cacheKey, output)
            output
        } catch (e: Exception) {
            null
        }
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimensionPx: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val maxSide = max(w, h)
        if (maxSide <= maxDimensionPx) return bitmap
        val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
        val newW = (w * ratio).roundToInt().coerceAtLeast(1)
        val newH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
