package com.example.swipeimages

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Size

private const val HASH_ROWS = 8
private const val HASH_COLS = HASH_ROWS + 1
/** Out of 64 bits. Lower = stricter (near-identical only), higher = looser (catches edits/crops too). */
private const val DUPLICATE_THRESHOLD = 8

data class DuplicateScanResult(
    /** Every photo except the best copy in each group, paired with the one it resembles. */
    val extras: List<Uri>,
    val referenceOf: Map<Uri, Uri>,
    val groupCount: Int
)

/**
 * Scans every image on the device, computes a difference-hash (dHash) thumbnail fingerprint for
 * each, and clusters near-identical hashes together with a union-find. Within each cluster the
 * largest file (best proxy for quality) is kept as the "original"; everything else in that
 * cluster is returned as a candidate for review.
 */
fun findDuplicates(context: Context, onProgress: (Int, Int) -> Unit): DuplicateScanResult {
    val infos = queryAllImageInfo(context)
    val total = infos.size
    val hashes = LongArray(total)

    for (i in infos.indices) {
        hashes[i] = try {
            val bitmap = context.contentResolver.loadThumbnail(infos[i].uri, Size(64, 64), null)
            computeDHash(bitmap)
        } catch (e: Exception) {
            0L
        }
        if (i % 5 == 0 || i == total - 1) onProgress(i + 1, total)
    }

    val parent = IntArray(total) { it }
    fun find(x: Int): Int {
        var root = x
        while (parent[root] != root) root = parent[root]
        var cur = x
        while (parent[cur] != root) {
            val next = parent[cur]
            parent[cur] = root
            cur = next
        }
        return root
    }
    fun union(a: Int, b: Int) {
        val rootA = find(a)
        val rootB = find(b)
        if (rootA != rootB) parent[rootA] = rootB
    }

    for (i in 0 until total) {
        for (j in i + 1 until total) {
            if (java.lang.Long.bitCount(hashes[i] xor hashes[j]) <= DUPLICATE_THRESHOLD) {
                union(i, j)
            }
        }
    }

    val groups = HashMap<Int, MutableList<Int>>()
    for (i in 0 until total) {
        groups.getOrPut(find(i)) { mutableListOf() }.add(i)
    }

    val extras = mutableListOf<Uri>()
    val referenceOf = mutableMapOf<Uri, Uri>()
    var groupCount = 0

    for (members in groups.values) {
        if (members.size < 2) continue
        groupCount++
        val bySizeDesc = members.sortedByDescending { infos[it].sizeBytes }
        val keptUri = infos[bySizeDesc.first()].uri
        for (memberIndex in bySizeDesc.drop(1)) {
            val uri = infos[memberIndex].uri
            extras.add(uri)
            referenceOf[uri] = keptUri
        }
    }

    return DuplicateScanResult(extras, referenceOf, groupCount)
}

private fun computeDHash(bitmap: Bitmap): Long {
    val resized = Bitmap.createScaledBitmap(bitmap, HASH_COLS, HASH_ROWS, true)
    var hash = 0L
    var bitIndex = 0
    for (y in 0 until HASH_ROWS) {
        for (x in 0 until HASH_ROWS) {
            val left = grayscale(resized.getPixel(x, y))
            val right = grayscale(resized.getPixel(x + 1, y))
            if (left < right) {
                hash = hash or (1L shl bitIndex)
            }
            bitIndex++
        }
    }
    return hash
}

private fun grayscale(pixel: Int): Int {
    val r = (pixel shr 16) and 0xFF
    val g = (pixel shr 8) and 0xFF
    val b = pixel and 0xFF
    return (r + g + b) / 3
}
