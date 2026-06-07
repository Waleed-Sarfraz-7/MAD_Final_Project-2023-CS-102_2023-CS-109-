package com.smartkhaata.utils

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.*

object FileHelper {

    /**
     * Copies a URI to the app's internal storage and returns the local file URI.
     * This ensures the app can access the image even if the original URI becomes invalid.
     */
    fun copyToInternal(context: Context, uri: Uri): Uri? {
        try {
            val extension = context.contentResolver.getType(uri)?.split("/")?.lastOrNull() ?: "jpg"
            val fileName = "profile_${UUID.randomUUID()}.$extension"
            val file = File(context.filesDir, fileName)

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            return Uri.fromFile(file)
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}
