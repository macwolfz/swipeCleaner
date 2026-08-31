package com.example.swipeimages

import android.content.Context

private const val PREFS_NAME = "swipe_images_prefs"
private const val KEY_SEEN_IDS = "seen_ids"
private const val KEY_PINNED_CATEGORIES = "pinned_categories"
private const val KEY_LANGUAGE = "language"
private const val ENTRY_DELIMITER = "|||"
private const val FIELD_DELIMITER = "::"

/** Tiny SharedPreferences wrapper for what's been swiped and which categories are pinned. */
object PhotoPrefs {

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSeenIds(context: Context): Set<String> {
        return prefs(context).getStringSet(KEY_SEEN_IDS, emptySet()) ?: emptySet()
    }

    fun markSeen(context: Context, id: String) {
        val updated = HashSet(getSeenIds(context))
        if (updated.add(id)) {
            prefs(context).edit().putStringSet(KEY_SEEN_IDS, updated).apply()
        }
    }

    fun getPinnedCategories(context: Context): List<PhotoBucket> {
        val raw = prefs(context).getString(KEY_PINNED_CATEGORIES, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(ENTRY_DELIMITER).mapNotNull { entry ->
            val parts = entry.split(FIELD_DELIMITER)
            if (parts.size == 4) {
                PhotoBucket(id = parts[0], name = parts[1], relativePath = parts[2], count = parts[3].toIntOrNull() ?: 0)
            } else {
                null
            }
        }
    }

    fun savePinnedCategories(context: Context, categories: List<PhotoBucket>) {
        val raw = categories.joinToString(ENTRY_DELIMITER) { bucket ->
            listOf(bucket.id, bucket.name, bucket.relativePath, bucket.count.toString()).joinToString(FIELD_DELIMITER)
        }
        prefs(context).edit().putString(KEY_PINNED_CATEGORIES, raw).apply()
    }

    /** null means "follow the system language". */
    fun getLanguage(context: Context): String? = prefs(context).getString(KEY_LANGUAGE, null)

    fun setLanguage(context: Context, languageCode: String) {
        prefs(context).edit().putString(KEY_LANGUAGE, languageCode).apply()
    }
}
