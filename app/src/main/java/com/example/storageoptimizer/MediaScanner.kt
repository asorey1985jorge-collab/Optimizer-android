package com.example.storageoptimizer

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.security.MessageDigest

data class MediaItem(
    val uri: Uri,
    val name: String,
    val size: Long,
    val dateModified: Long
)

data class ScanResult(
    val totalItems: Int,
    val totalBytes: Long,
    val largeItems: List<MediaItem>,
    val duplicateGroups: List<List<MediaItem>>
) {
    /** Espacio que se liberaría dejando una copia de cada grupo duplicado. */
    val recoverableBytes: Long
        get() = duplicateGroups.sumOf { group -> group.first().size * (group.size - 1) }
}

/**
 * Escanea fotos y videos desde MediaStore. Solo lee: no borra nada.
 */
object MediaScanner {

    private const val LARGE_BYTES = 100L * 1024 * 1024

    fun scan(context: Context): ScanResult {
        val items = queryCollection(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI) +
                queryCollection(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)

        return ScanResult(
            totalItems = items.size,
            totalBytes = items.sumOf { it.size },
            largeItems = items.filter { it.size >= LARGE_BYTES }.sortedByDescending { it.size },
            duplicateGroups = findDuplicates(context, items)
        )
    }

    private fun queryCollection(context: Context, collection: Uri): List<MediaItem> {
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED
        )
        val items = mutableListOf<MediaItem>()

        context.contentResolver.query(collection, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)

            while (cursor.moveToNext()) {
                items += MediaItem(
                    uri = ContentUris.withAppendedId(collection, cursor.getLong(idCol)),
                    name = cursor.getString(nameCol) ?: "",
                    size = cursor.getLong(sizeCol),
                    dateModified = cursor.getLong(dateCol)
                )
            }
        }
        return items
    }

    /** Agrupa por tamaño primero y, solo dentro de cada grupo, calcula el hash. */
    private fun findDuplicates(context: Context, items: List<MediaItem>): List<List<MediaItem>> {
        val result = mutableListOf<List<MediaItem>>()

        items.filter { it.size > 0 }
            .groupBy { it.size }
            .values
            .filter { it.size > 1 }
            .forEach { sameSize ->
                sameSize
                    .mapNotNull { item -> hashOf(context, item.uri)?.let { it to item } }
                    .groupBy({ it.first }, { it.second })
                    .values
                    .filter { it.size > 1 }
                    .forEach { result += it }
            }

        return result.sortedByDescending { it.first().size }
    }

    private fun hashOf(context: Context, uri: Uri): String? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { stream ->
                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(1024 * 1024)
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }
        } catch (e: Exception) {
            null
        }
    }
}
