package com.example.petcare.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File

object ImageUtils {
    fun copyImageToAppPrivateStorage(context: Context, uri: Uri): String? {
        return try {
            val photosDir = File(context.filesDir, "pet_photos")
            if (!photosDir.exists()) {
                photosDir.mkdirs()
            }
            val destinationFile = File(photosDir, "pet_photo_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destinationFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            destinationFile.absolutePath
        } catch (e: Exception) {
            Log.e("ImageUtils", "Failed to copy image to private storage", e)
            null
        }
    }
}
