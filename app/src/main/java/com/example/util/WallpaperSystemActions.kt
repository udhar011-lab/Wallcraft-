package com.example.util

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.DrawableRes
import com.example.model.WallpaperApplyTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object WallpaperSystemActions {

    private const val TARGET_WIDTH = 1080
    private const val TARGET_HEIGHT = 1920

    /**
     * Center-crops any source Bitmap onto an exact 1080x1920 (9:16 vertical) Canvas
     * matching CSS object-cover behavior cleanly.
     */
    fun centerCropTo1080x1920(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(TARGET_WIDTH, TARGET_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val srcWidth = source.width.toFloat()
        val srcHeight = source.height.toFloat()
        val targetAspect = TARGET_WIDTH.toFloat() / TARGET_HEIGHT.toFloat()
        val srcAspect = srcWidth / srcHeight

        val srcRect = if (srcAspect > targetAspect) {
            // Source is wider than 9:16 -> crop left and right evenly
            val cropWidth = (srcHeight * targetAspect).toInt().coerceAtLeast(1)
            val left = ((source.width - cropWidth) / 2).coerceAtLeast(0)
            Rect(left, 0, (left + cropWidth).coerceAtMost(source.width), source.height)
        } else {
            // Source is taller than 9:16 -> crop top and bottom evenly
            val cropHeight = (srcWidth / targetAspect).toInt().coerceAtLeast(1)
            val top = ((source.height - cropHeight) / 2).coerceAtLeast(0)
            Rect(0, top, source.width, (top + cropHeight).coerceAtMost(source.height))
        }

        val dstRect = Rect(0, 0, TARGET_WIDTH, TARGET_HEIGHT)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return output
    }

    /**
     * Downloads a remote image URL strictly as binary bytes (never as text)
     * and center-crops it to an exact 1080x1920 9:16 vertical Bitmap.
     */
    suspend fun downloadAndCenterCrop1080x1920(imageUrl: String): Result<Bitmap> =
        withContext(Dispatchers.IO) {
            runCatching {
                var currentUrl = imageUrl
                var redirects = 0
                var decoded: Bitmap? = null

                while (redirects <= 5) {
                    val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        instanceFollowRedirects = true
                        connectTimeout = 15_000
                        readTimeout = 25_000
                        setRequestProperty("Accept", "image/jpeg,image/png,image/webp,image/*")
                        setRequestProperty("User-Agent", "WallCraft-Android/1.0")
                    }

                    try {
                        val status = connection.responseCode
                        if (status in 300..399) {
                            val location = connection.getHeaderField("Location")
                                ?: throw IOException("Redirect missing location.")
                            currentUrl = URL(URL(currentUrl), location).toString()
                            redirects++
                            continue
                        }
                        if (status !in 200..299) {
                            throw IOException("Image host declined direct download (HTTP $status).")
                        }
                        val bytes = connection.inputStream.use { it.readBytes() }
                        if (bytes.isEmpty()) {
                            throw IOException("Empty image data.")
                        }
                        decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            ?: throw IOException("Unsupported image format.")
                        break
                    } finally {
                        connection.disconnect()
                    }
                }

                val source = decoded ?: throw IOException("Could not load image.")
                try {
                    centerCropTo1080x1920(source)
                } finally {
                    if (source != null && !source.isRecycled) {
                        source.recycle()
                    }
                }
            }
        }

    suspend fun applyWallpaper(
        context: Context,
        bitmap: Bitmap,
        target: WallpaperApplyTarget
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cropped = if (bitmap.width == TARGET_WIDTH && bitmap.height == TARGET_HEIGHT) {
                bitmap
            } else {
                centerCropTo1080x1920(bitmap)
            }
            val manager = WallpaperManager.getInstance(context)
            val flags = when (target) {
                WallpaperApplyTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperApplyTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperApplyTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            manager.setBitmap(cropped, null, true, flags)
            if (cropped !== bitmap && !cropped.isRecycled) {
                cropped.recycle()
            }
            Unit
        }
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        filePrefix: String = "WallCraft_1080x1920"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cropped = if (bitmap.width == TARGET_WIDTH && bitmap.height == TARGET_HEIGHT) {
                bitmap
            } else {
                centerCropTo1080x1920(bitmap)
            }
            val filename = "${filePrefix}_${System.currentTimeMillis()}.jpg"
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/WallCraft"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore entry for wallpaper.")

            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    if (!cropped.compress(Bitmap.CompressFormat.JPEG, 95, stream)) {
                        throw IllegalStateException("Failed to encode 1080x1920 wallpaper JPG.")
                    }
                } ?: throw IllegalStateException("Could not open output stream.")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                filename
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            } finally {
                if (cropped !== bitmap && !cropped.isRecycled) {
                    cropped.recycle()
                }
            }
        }
    }

    suspend fun decodeLocalFile(path: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)
    }

    suspend fun decodeDrawable(context: Context, @DrawableRes resId: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(context.resources, resId)
        }
}
