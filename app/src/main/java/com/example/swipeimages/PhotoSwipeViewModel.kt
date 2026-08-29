package com.example.swipeimages

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen { HOME, FOLDER_PICKER, LOADING, NO_PHOTOS, SWIPING, DONE, REVIEW }

/** A photo queued to be filed into a category folder, batched so only one system prompt is needed. */
data class PendingMove(val uri: Uri, val bucket: PhotoBucket)

class PhotoSwipeViewModel(application: Application) : AndroidViewModel(application) {

    val photos = mutableStateListOf<Uri>()
    val pendingDelete = mutableStateListOf<Uri>()
    val pendingMoves = mutableStateListOf<PendingMove>()
    val allBuckets = mutableStateListOf<PhotoBucket>()
    val pinnedCategories = mutableStateListOf<PhotoBucket>()

    var currentIndex = mutableStateOf(0)
        private set

    var screen = mutableStateOf(AppScreen.HOME)
        private set

    var showOnlyUnseen = mutableStateOf(true)
        private set

    var selectedBucket = mutableStateOf<PhotoBucket?>(null)
        private set

    val currentPhoto: Uri?
        get() = photos.getOrNull(currentIndex.value)

    val remainingCount: Int
        get() = (photos.size - currentIndex.value).coerceAtLeast(0)

    init {
        pinnedCategories.addAll(PhotoPrefs.getPinnedCategories(getApplication<Application>()))
    }

    fun loadHomeData() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val buckets = withContext(Dispatchers.IO) { queryBuckets(context) }
            allBuckets.clear()
            allBuckets.addAll(buckets)
        }
    }

    fun openFolderPicker() {
        screen.value = AppScreen.FOLDER_PICKER
    }

    fun goHome() {
        screen.value = AppScreen.HOME
    }

    fun selectAllPhotos() {
        selectedBucket.value = null
        loadPhotos()
    }

    fun selectFolder(bucket: PhotoBucket) {
        selectedBucket.value = bucket
        loadPhotos()
    }

    fun loadPhotos() {
        screen.value = AppScreen.LOADING
        viewModelScope.launch {
            val context = getApplication<Application>()
            val seenIds = PhotoPrefs.getSeenIds(context)
            val onlyUnseen = showOnlyUnseen.value
            val bucketId = selectedBucket.value?.id
            val loaded = withContext(Dispatchers.IO) {
                queryImages(context, bucketId).filter { uri -> !onlyUnseen || idOf(uri) !in seenIds }
            }
            photos.clear()
            photos.addAll(loaded)
            currentIndex.value = 0
            pendingDelete.clear()
            screen.value = if (loaded.isEmpty()) AppScreen.NO_PHOTOS else AppScreen.SWIPING
        }
    }

    fun setShowOnlyUnseen(value: Boolean) {
        showOnlyUnseen.value = value
        loadPhotos()
    }

    fun setPinnedCategories(categories: List<PhotoBucket>) {
        val capped = categories.take(3)
        pinnedCategories.clear()
        pinnedCategories.addAll(capped)
        PhotoPrefs.savePinnedCategories(getApplication<Application>(), capped)
    }

    private fun idOf(uri: Uri): String = uri.lastPathSegment ?: uri.toString()

    fun keepCurrent() = advance()

    fun markCurrentForDeletion() {
        currentPhoto?.let { pendingDelete.add(it) }
        advance()
    }

    /** Queues the current photo to be filed into [bucket], marks it kept/seen, and advances. */
    fun queueCategoryMove(bucket: PhotoBucket) {
        currentPhoto?.let { pendingMoves.add(PendingMove(it, bucket)) }
        advance()
    }

    fun clearPendingMoves(moved: List<PendingMove>) {
        pendingMoves.removeAll(moved.toSet())
    }

    private fun advance() {
        currentPhoto?.let { PhotoPrefs.markSeen(getApplication<Application>(), idOf(it)) }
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
