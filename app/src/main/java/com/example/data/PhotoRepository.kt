package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.random.Random

class PhotoRepository(
    private val context: Context,
    private val photoDao: PhotoDao,
    private val preferencesManager: PreferencesManager
) {

    private val localPhotoDir: File
        get() = File(context.filesDir, "widget_photos").apply { mkdirs() }

    val albumsFlow: Flow<List<AlbumEntity>> = photoDao.observeAlbums()
    val allPhotosFlow: Flow<List<PhotoEntity>> = photoDao.observeAllPhotos()

    fun observePhotosForAlbum(albumId: Long): Flow<List<PhotoEntity>> {
        return photoDao.observePhotosForAlbum(albumId)
    }

    /**
     * Initializes a clean default album without any placeholder photos,
     * and removes any legacy seeded placeholder files or empty starter albums if present.
     */
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        // Delete any physical seed_*.jpg files in localPhotoDir
        localPhotoDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("seed_")) {
                runCatching { file.delete() }
            }
        }

        // Purge any database records pointing to placeholder drawable resources or seed_ files
        val allExistingAlbums = photoDao.getAllAlbums()
        for (album in allExistingAlbums) {
            val photos = photoDao.getPhotosForAlbum(album.id)
            for (photo in photos) {
                val file = File(photo.localFilePath)
                if (
                    photo.originalUri.startsWith("android.resource://") ||
                    file.name.startsWith("seed_") ||
                    !file.exists()
                ) {
                    runCatching { file.delete() }
                    photoDao.deletePhotoById(photo.id)
                }
            }
        }

        // Remove empty legacy starter albums ("Memories", "Minimal & Travel") if they have no user photos
        for (album in photoDao.getAllAlbums()) {
            val remainingPhotos = photoDao.getPhotosForAlbum(album.id)
            if (remainingPhotos.isEmpty() && (album.name == "Memories" || album.name == "Minimal & Travel")) {
                photoDao.deleteAlbumById(album.id)
            }
        }

        val currentAlbums = photoDao.getAllAlbums()
        if (currentAlbums.isEmpty()) {
            val defaultAlbumId = photoDao.insertAlbum(
                AlbumEntity(
                    name = "My Photos",
                    subtitle = "Personal Collection"
                )
            )
            preferencesManager.setSelectedAlbumId(defaultAlbumId)
            preferencesManager.setManualPhotoId(-1L)
            preferencesManager.setCurrentDisplayedPhotoId(-1L)
            preferencesManager.markInitialSeedDone(defaultAlbumId, -1L)
        } else {
            val firstAlbum = currentAlbums.first()
            val firstPhoto = photoDao.getPhotosForAlbum(firstAlbum.id).firstOrNull()
            if (firstPhoto == null) {
                preferencesManager.setManualPhotoId(-1L)
                preferencesManager.setCurrentDisplayedPhotoId(-1L)
            }
            preferencesManager.markInitialSeedDone(firstAlbum.id, firstPhoto?.id ?: -1L)
        }

        BitmapOptimizer.clearCache()
    }

    /**
     * Imports multiple user-picked photo URIs into the specified album.
     * Copies and downsamples each image to private app files so URIs never expire.
     */
    suspend fun importPhotosFromUris(albumId: Long, uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        var nextOrder = photoDao.getMaxSortOrder(albumId) + 1
        var importedCount = 0
        var firstInsertedId = -1L

        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            val destFile = File(localPhotoDir, "photo_${albumId}_${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg")
            val dims = BitmapOptimizer.copyAndDownsampleUriToFile(context, uri, destFile)
            if (dims != null && destFile.exists()) {
                val photoId = photoDao.insertPhoto(
                    PhotoEntity(
                        albumId = albumId,
                        localFilePath = destFile.absolutePath,
                        originalUri = uri.toString(),
                        title = "Photo ${nextOrder + 1}",
                        sortOrder = nextOrder,
                        width = dims.first,
                        height = dims.second
                    )
                )
                if (firstInsertedId == -1L) {
                    firstInsertedId = photoId
                }
                nextOrder++
                importedCount++
            }
        }

        if (importedCount > 0 && firstInsertedId > 0L) {
            val settings = preferencesManager.getSettingsSnapshot()
            val currentPhotos = photoDao.getPhotosForAlbum(albumId)
            if (settings.currentDisplayedPhotoId <= 0L || currentPhotos.none { it.id == settings.currentDisplayedPhotoId }) {
                preferencesManager.setCurrentDisplayedPhotoId(firstInsertedId)
            }
            if (settings.manualPhotoId <= 0L || currentPhotos.none { it.id == settings.manualPhotoId }) {
                preferencesManager.setManualPhotoId(firstInsertedId)
            }
        }

        importedCount
    }

    suspend fun createAlbum(name: String, subtitle: String = "Custom Collection"): Long = withContext(Dispatchers.IO) {
        val cleanName = name.trim().ifEmpty { "New Album" }
        photoDao.insertAlbum(
            AlbumEntity(
                name = cleanName,
                subtitle = subtitle.trim().ifEmpty { "Custom Collection" }
            )
        )
    }

    suspend fun renameAlbum(album: AlbumEntity, newName: String) = withContext(Dispatchers.IO) {
        val cleanName = newName.trim()
        if (cleanName.isNotEmpty()) {
            photoDao.updateAlbum(album.copy(name = cleanName))
        }
    }

    suspend fun deleteAlbum(albumId: Long) = withContext(Dispatchers.IO) {
        val allAlbums = photoDao.getAllAlbums()
        if (allAlbums.size <= 1) {
            val photos = photoDao.getPhotosForAlbum(albumId)
            photos.forEach { deletePhoto(it) }
            return@withContext
        }

        val photos = photoDao.getPhotosForAlbum(albumId)
        photos.forEach { photo ->
            runCatching { File(photo.localFilePath).delete() }
        }
        photoDao.deleteAlbumById(albumId)
        BitmapOptimizer.clearCache()

        val settings = preferencesManager.getSettingsSnapshot()
        if (settings.selectedAlbumId == albumId) {
            val fallbackAlbum = photoDao.getAllAlbums().firstOrNull()
            if (fallbackAlbum != null) {
                preferencesManager.setSelectedAlbumId(fallbackAlbum.id)
                val firstPhoto = photoDao.getPhotosForAlbum(fallbackAlbum.id).firstOrNull()
                preferencesManager.setCurrentDisplayedPhotoId(firstPhoto?.id ?: -1L)
            }
        }
    }

    suspend fun deletePhoto(photo: PhotoEntity) = withContext(Dispatchers.IO) {
        runCatching { File(photo.localFilePath).delete() }
        photoDao.deletePhotoById(photo.id)
        BitmapOptimizer.clearCache()

        val remaining = photoDao.getPhotosForAlbum(photo.albumId)
        val reindexed = remaining.mapIndexed { index, item ->
            item.copy(sortOrder = index)
        }
        photoDao.updatePhotos(reindexed)

        val settings = preferencesManager.getSettingsSnapshot()
        if (settings.currentDisplayedPhotoId == photo.id || settings.manualPhotoId == photo.id) {
            val fallbackId = reindexed.firstOrNull()?.id ?: -1L
            if (settings.manualPhotoId == photo.id) {
                preferencesManager.setManualPhotoId(fallbackId)
            }
            if (settings.currentDisplayedPhotoId == photo.id) {
                preferencesManager.setCurrentDisplayedPhotoId(fallbackId)
            }
        }
    }

    suspend fun movePhoto(albumId: Long, photoId: Long, direction: Int) = withContext(Dispatchers.IO) {
        val list = photoDao.getPhotosForAlbum(albumId).toMutableList()
        val currentIndex = list.indexOfFirst { it.id == photoId }
        if (currentIndex == -1) return@withContext
        val targetIndex = (currentIndex + direction).coerceIn(0, list.lastIndex)
        if (currentIndex == targetIndex) return@withContext

        val item = list.removeAt(currentIndex)
        list.add(targetIndex, item)

        val updated = list.mapIndexed { index, photo ->
            photo.copy(sortOrder = index)
        }
        photoDao.updatePhotos(updated)
    }

    suspend fun resolveActivePhoto(advanceToNext: Boolean = false): PhotoEntity? = withContext(Dispatchers.IO) {
        pruneMissingFiles()
        val settings = preferencesManager.getSettingsSnapshot()
        var photos = photoDao.getPhotosForAlbum(settings.selectedAlbumId)

        if (photos.isEmpty()) {
            val allAlbums = photoDao.getAllAlbums()
            val validAlbum = allAlbums.firstOrNull { it.id == settings.selectedAlbumId } ?: allAlbums.firstOrNull()
            if (validAlbum != null && validAlbum.id != settings.selectedAlbumId) {
                preferencesManager.setSelectedAlbumId(validAlbum.id)
                photos = photoDao.getPhotosForAlbum(validAlbum.id)
            }
        }

        if (photos.isEmpty()) return@withContext null

        if (settings.displayMode == WidgetDisplayMode.MANUAL && !advanceToNext) {
            val manualMatch = photos.find { it.id == settings.manualPhotoId }
                ?: photos.find { it.id == settings.currentDisplayedPhotoId }
                ?: photos.first()
            if (settings.currentDisplayedPhotoId != manualMatch.id) {
                preferencesManager.setCurrentDisplayedPhotoId(manualMatch.id)
            }
            return@withContext manualMatch
        }

        if (!advanceToNext) {
            val currentMatch = photos.find { it.id == settings.currentDisplayedPhotoId }
                ?: photos.first()
            if (settings.currentDisplayedPhotoId != currentMatch.id) {
                preferencesManager.setCurrentDisplayedPhotoId(currentMatch.id)
            }
            return@withContext currentMatch
        }

        val nextPhoto = if (photos.size == 1) {
            photos.first()
        } else {
            when (settings.order) {
                SlideshowOrder.SEQUENTIAL -> {
                    val currentIndex = photos.indexOfFirst { it.id == settings.currentDisplayedPhotoId }
                    val nextIndex = if (currentIndex == -1) 0 else (currentIndex + 1) % photos.size
                    photos[nextIndex]
                }
                SlideshowOrder.RANDOM -> {
                    val candidates = photos.filter { it.id != settings.currentDisplayedPhotoId }
                    candidates[Random.nextInt(candidates.size)]
                }
            }
        }

        preferencesManager.setCurrentDisplayedPhotoId(nextPhoto.id)
        if (settings.displayMode == WidgetDisplayMode.MANUAL) {
            preferencesManager.setManualPhotoId(nextPhoto.id)
        }
        nextPhoto
    }

    suspend fun pruneMissingFiles() = withContext(Dispatchers.IO) {
        val albums = photoDao.getAllAlbums()
        for (album in albums) {
            val photos = photoDao.getPhotosForAlbum(album.id)
            for (photo in photos) {
                val file = File(photo.localFilePath)
                if (!file.exists() || file.length() == 0L) {
                    photoDao.deletePhotoById(photo.id)
                }
            }
        }
    }
}
