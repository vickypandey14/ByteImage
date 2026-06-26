package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.roundToInt

object ImageProcessor {

    data class ImageMetadata(
        val name: String,
        val size: Long,
        val width: Int,
        val height: Int,
        val format: String,
        val mimeType: String
    )

    data class ConversionResult(
        val success: Boolean,
        val savedUri: Uri?,
        val savedPath: String?,
        val originalSize: Long,
        val convertedSize: Long,
        val width: Int,
        val height: Int,
        val errorMessage: String? = null
    )

    fun getImageMetadata(context: Context, uri: Uri): ImageMetadata? {
        return try {
            val contentResolver = context.contentResolver
            var name = "image_${System.currentTimeMillis()}"
            var size = 0L

            // Try to query MediaStore for name and size
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) {
                        name = cursor.getString(nameIndex)
                    }
                    if (sizeIndex != -1) {
                        size = cursor.getLong(sizeIndex)
                    }
                }
            }

            // Fallback for file sizes if query didn't return size
            if (size == 0L) {
                contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    size = afd.length
                }
            }

            // Get dimensions and mime type
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            contentResolver.openInputStream(uri)?.use { inputStream ->
                BitmapFactory.decodeStream(inputStream, null, options)
            }

            val width = options.outWidth
            val height = options.outHeight
            val mimeType = options.outMimeType ?: "image/unknown"
            val format = mimeType.substringAfterLast("/", "").uppercase()

            ImageMetadata(
                name = name,
                size = size,
                width = width,
                height = height,
                format = format.ifEmpty { "UNKNOWN" },
                mimeType = mimeType
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun estimateConvertedSize(originalSize: Long, targetFormat: String, quality: Int): Long {
        val multiplier = when (targetFormat.uppercase()) {
            "PNG" -> 1.5
            "WEBP" -> (quality / 100.0) * 0.4
            "JPG", "JPEG" -> (quality / 100.0) * 0.6
            else -> 0.8
        }
        return (originalSize * multiplier).toLong().coerceAtLeast(1024L)
    }

    fun convertImage(
        context: Context,
        sourceUri: Uri,
        targetFormat: String,
        quality: Int,
        resizeWidth: Int?,
        resizeHeight: Int?,
        keepOriginalResolution: Boolean,
        removeMetadata: Boolean, // Automatically true when re-compressing
        customName: String? = null
    ): ConversionResult {
        var bitmap: Bitmap? = null
        var outputStream: OutputStream? = null
        var fileUri: Uri? = null
        var filePath: String? = null

        try {
            val contentResolver = context.contentResolver
            val originalMeta = getImageMetadata(context, sourceUri) ?: return ConversionResult(
                success = false,
                savedUri = null,
                savedPath = null,
                originalSize = 0,
                convertedSize = 0,
                width = 0,
                height = 0,
                errorMessage = "Failed to load original image metadata"
            )

            // 1. Decode bitmap
            val options = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            contentResolver.openInputStream(sourceUri)?.use { inputStream ->
                bitmap = BitmapFactory.decodeStream(inputStream, null, options)
            }

            val currentBitmap = bitmap ?: return ConversionResult(
                success = false,
                savedUri = null,
                savedPath = null,
                originalSize = originalMeta.size,
                convertedSize = 0,
                width = 0,
                height = 0,
                errorMessage = "Failed to decode image data"
            )

            // 2. Resize if requested and not keeping original resolution
            var processedBitmap = currentBitmap
            if (!keepOriginalResolution && resizeWidth != null && resizeHeight != null &&
                (resizeWidth != currentBitmap.width || resizeHeight != currentBitmap.height)
            ) {
                processedBitmap = Bitmap.createScaledBitmap(currentBitmap, resizeWidth, resizeHeight, true)
            }

            // 3. Determine custom output display name
            val originalBaseName = if (originalMeta.name.contains(".")) {
                originalMeta.name.substringBeforeLast(".")
            } else {
                originalMeta.name
            }
            val outputBaseName = if (!customName.isNullOrBlank()) {
                customName
            } else {
                "${originalBaseName}_converted"
            }
            val ext = targetFormat.lowercase()
            val outputFileName = "$outputBaseName.$ext"

            // 4. Save to MediaStore (Pictures public directory)
            val formatEnum = when (targetFormat.uppercase()) {
                "PNG" -> Bitmap.CompressFormat.PNG
                "WEBP" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                "JPG", "JPEG" -> Bitmap.CompressFormat.JPEG
                else -> Bitmap.CompressFormat.JPEG
            }

            val mimeType = when (targetFormat.uppercase()) {
                "PNG" -> "image/png"
                "WEBP" -> "image/webp"
                else -> "image/jpeg"
            }

            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, outputFileName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ByteConverter")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }

            fileUri = contentResolver.insert(collection, contentValues) ?: throw Exception("Failed to insert MediaStore record")
            outputStream = contentResolver.openOutputStream(fileUri) ?: throw Exception("Failed to open output stream")

            // Compress bitmap to output stream
            processedBitmap.compress(formatEnum, quality, outputStream)
            outputStream.flush()
            outputStream.close()

            // Update MediaStore to indicate we are finished writing
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                contentResolver.update(fileUri, contentValues, null, null)
            }

            // Get absolute file path if possible
            filePath = getPathFromUri(context, fileUri)

            // Measure converted size
            var convertedSize = 0L
            contentResolver.openAssetFileDescriptor(fileUri, "r")?.use { afd ->
                convertedSize = afd.length
            }

            // Recycle intermediate bitmap if we created a scaled version
            if (processedBitmap != currentBitmap) {
                processedBitmap.recycle()
            }
            currentBitmap.recycle()

            return ConversionResult(
                success = true,
                savedUri = fileUri,
                savedPath = filePath ?: fileUri.toString(),
                originalSize = originalMeta.size,
                convertedSize = convertedSize,
                width = processedBitmap.width,
                height = processedBitmap.height
            )

        } catch (e: Exception) {
            e.printStackTrace()
            // Clean up if fileUri was created
            fileUri?.let { uri ->
                try {
                    context.contentResolver.delete(uri, null, null)
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }
            return ConversionResult(
                success = false,
                savedUri = null,
                savedPath = null,
                originalSize = 0,
                convertedSize = 0,
                width = 0,
                height = 0,
                errorMessage = e.localizedMessage ?: e.message ?: "Unknown conversion error"
            )
        }
    }

    private fun getPathFromUri(context: Context, uri: Uri): String? {
        var path: String? = null
        val projection = arrayOf(MediaStore.Images.Media.DATA)
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            val columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
            if (cursor.moveToFirst()) {
                path = cursor.getString(columnIndex)
            }
        }
        return path
    }
}
