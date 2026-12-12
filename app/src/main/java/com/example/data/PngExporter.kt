package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PngExporter {

    /**
     * Zero-permission gallery export via MediaStore on API 29+.
     * Returns true if saved directly to Gallery, or false if caller should fall back to SAF CreateDocument on API 24-28.
     */
    suspend fun saveToGalleryIfSupported(
        context: Context,
        bitmap: Bitmap,
        sceneName: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return@withContext Result.success(false)
        }
        try {
            val safeName = sceneName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "bryce_render" }
            val filename = "${safeName}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Bryce3DStudio")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext Result.failure(IllegalStateException("Could not create MediaStore entry"))

            resolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            } ?: return@withContext Result.failure(IllegalStateException("Could not open MediaStore stream"))

            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun writeToUri(context: Context, uri: Uri, bitmap: Bitmap): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            } ?: return@withContext Result.failure(IllegalStateException("Cannot open output stream"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createShareIntent(context: Context, bitmap: Bitmap, sceneName: String): Result<Intent> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, "renders").apply { mkdirs() }
                val safeName = sceneName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "bryce_render" }
                val outFile = File(dir, "${safeName}.png")
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, "Bryce 3D Render: $sceneName")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                Result.success(Intent.createChooser(shareIntent, "Share Bryce 3D Render"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
