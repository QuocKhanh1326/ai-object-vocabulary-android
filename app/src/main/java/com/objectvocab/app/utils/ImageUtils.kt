package com.objectvocab.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object ImageUtils {
    private const val TAG = "ImageUtils"

    fun copyImageToInternalStorage(context: Context, uri: Uri): String? {
        try {
            Log.d(TAG, "Copying image from URI: $uri")

            val bitmap = if (Build.VERSION.SDK_INT < 29) {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            } else {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source)
            }

            val timestamp = System.currentTimeMillis()
            val fileName = "detection_$timestamp.jpg"

            val imagesDir = File(context.filesDir, "detection_images")
            if (!imagesDir.exists()) {
                imagesDir.mkdirs()
            }

            val imageFile = File(imagesDir, fileName)

            FileOutputStream(imageFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }

            Log.d(TAG, "Image copied to: ${imageFile.absolutePath}")
            return imageFile.absolutePath

        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy image", e)
            return null
        }
    }

    fun loadBitmap(context: Context, path: String): Bitmap? {
        return try {
            when {
                path.startsWith("content://") || path.startsWith("file://") -> {
                    val uri = Uri.parse(path)
                    if (Build.VERSION.SDK_INT < 29) {
                        @Suppress("DEPRECATION")
                        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    } else {
                        val source = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(source)
                    }
                }
                else -> {
                    BitmapFactory.decodeFile(path)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load bitmap from: $path", e)
            null
        }
    }

    fun cleanupOldImages(context: Context) {
        try {
            val imagesDir = File(context.filesDir, "detection_images")
            if (!imagesDir.exists()) return

            val files = imagesDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return

            if (files.size > 50) {
                files.drop(50).forEach { file ->
                    if (file.delete()) {
                        Log.d(TAG, "Deleted old image: ${file.name}")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cleanup old images", e)
        }
    }
}
