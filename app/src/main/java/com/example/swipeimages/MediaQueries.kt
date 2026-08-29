package com.example.swipeimages

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

/** A real folder/album already on the device, e.g. "Camera", "Screenshots", "WhatsApp Images". */
data class PhotoBucket(
    val id: String,
    val name: String,
    val relativePath: String,
    val count: Int
)

fun queryImages(context: Context, bucketId: String?): List<Uri> {
    val result = mutableListOf<Uri>()
    val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(MediaStore.Images.Media._ID)
    val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
    val selection = if (bucketId != null) "${MediaStore.Images.Media.BUCKET_ID} = ?" else null
    val selectionArgs = if (bucketId != null) arrayOf(bucketId) else null

    context.contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
        while (cursor.moveToNext()) {
            result.add(ContentUris.withAppendedId(collection, cursor.getLong(idColumn)))
        }
    }
    return result
}

data class ImageInfo(val uri: Uri, val sizeBytes: Long)

fun queryAllImageInfo(context: Context): List<ImageInfo> {
    val result = mutableListOf<ImageInfo>()
    val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.SIZE)

    context.contentResolver.query(collection, projection, null, null, null)?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
        val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
        while (cursor.moveToNext()) {
            val uri = ContentUris.withAppendedId(collection, cursor.getLong(idColumn))
            result.add(ImageInfo(uri, cursor.getLong(sizeColumn)))
        }
    }
    return result
}

/** Distinct existing folders on the device, most populous first. */
fun queryBuckets(context: Context): List<PhotoBucket> {
    data class Acc(val name: String, val path: String, var count: Int)

    val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(
        MediaStore.Images.Media.BUCKET_ID,
        MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
        MediaStore.Images.Media.RELATIVE_PATH
    )
    val map = LinkedHashMap<String, Acc>()

    context.contentResolver.query(collection, projection, null, null, null)?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
        val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
        val pathColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.RELATIVE_PATH)
        while (cursor.moveToNext()) {
            val id = cursor.getString(idColumn) ?: continue
            val name = cursor.getString(nameColumn) ?: continue
            val path = cursor.getString(pathColumn) ?: continue
            val existing = map[id]
            if (existing != null) {
                existing.count += 1
            } else {
                map[id] = Acc(name, path, 1)
            }
        }
    }

    return map.entries
        .map { (id, acc) -> PhotoBucket(id, acc.name, acc.path, acc.count) }
        .sortedByDescending { it.count }
}
