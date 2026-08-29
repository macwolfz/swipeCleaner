package com.example.swipeimages

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen { LOADING, NO_PHOTOS, SWIPING, DONE, REVIEW }

class PhotoSwipeViewModel : ViewModel() {

    val photos = mutableStateListOf<Uri>()
    val pendingDelete = mutableStateListOf<Uri>()

    var currentIndex = mutableStateOf(0)
        private set

    var screen = mutableStateOf(AppScreen.LOADING)
        private set

    val currentPhoto: Uri?
        get() = photos.getOrNull(currentIndex.value)

    val remainingCount: Int
        get() = (photos.size - currentIndex.value).coerceAtLeast(0)

    fun loadPhotos(context: Context) {
        screen.value = AppScreen.LOADING
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { queryImages(context) }
            photos.clear()
            photos.addAll(loaded)
            currentIndex.value = 0
            pendingDelete.clear()
            screen.value = if (loaded.isEmpty()) AppScreen.NO_PHOTOS else AppScreen.SWIPING
        }
    }

    private fun queryImages(context: Context): List<Uri> {
        val result = mutableListOf<Uri>()
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Images.Media._ID)
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            while (cursor.moveToNext()) {
                result.add(ContentUris.withAppendedId(collection, cursor.getLong(idColumn)))
            }
        }
        return result
    }

    fun keepCurrent() = advance()

    fun markCurrentForDeletion() {
        currentPhoto?.let { pendingDelete.add(it) }
        advance()
    }

    private fun advance() {
        if (currentIndex.value < photos.size - 1) {
            currentIndex.value += 1
        } else {
            currentIndex.value = photos.size
            screen.value = AppScreen.DONE
        }
    }

    fun openReview() {
        screen.value = AppScreen.REVIEW
    }

    fun closeReview() {
        screen.value = if (currentIndex.value >= photos.size) AppScreen.DONE else AppScreen.SWIPING
    }

    fun unmarkFromReview(uri: Uri) {
        pendingDelete.remove(uri)
    }

    fun onTrashHandled(deletedUris: List<Uri>) {
        pendingDelete.removeAll(deletedUris.toSet())
        screen.value = if (currentIndex.value >= photos.size) AppScreen.DONE else AppScreen.SWIPING
    }
}
