package io.onehome.launcher

import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

/** Permission and MediaStore operations for the optional photo background. */
internal class GalleryRepository(private val context: Context) {
    fun permissionNames(): Array<String> = when {
        Build.VERSION.SDK_INT >= 34 -> arrayOf(
            android.Manifest.permission.READ_MEDIA_IMAGES,
            android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        Build.VERSION.SDK_INT >= 33 -> arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES)
        else -> arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun hasAccess(): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= 34) {
            listOf(
                android.Manifest.permission.READ_MEDIA_IMAGES,
                android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
        } else if (Build.VERSION.SDK_INT >= 33) {
            listOf(android.Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            listOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        return permissions.any {
            context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun recentPhotos(limit: Int = MAX_PHOTOS): List<Uri> {
        if (!hasAccess()) return emptyList()
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val idColumn = MediaStore.Images.Media._ID
        val dateColumn = MediaStore.Images.Media.DATE_ADDED
        val result = mutableListOf<Uri>()
        context.contentResolver.query(collection, arrayOf(idColumn), null, null, "$dateColumn DESC")?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(idColumn)
            while (cursor.moveToNext() && result.size < limit) {
                result += ContentUris.withAppendedId(collection, cursor.getLong(idIndex))
            }
        }
        return result
    }

    fun loadPhoto(uri: Uri): Bitmap? = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = 4 })
        }
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val MAX_PHOTOS = 80
    }
}
