package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlbumEntity
import com.example.data.ImageCropAlignment
import com.example.data.ImageScaleMode
import com.example.data.PhotoDatabase
import com.example.data.PhotoEntity
import com.example.data.PhotoRepository
import com.example.data.PhotoTransition
import com.example.data.PreferencesManager
import com.example.data.SlideshowInterval
import com.example.data.SlideshowOrder
import com.example.data.ThemeMode
import com.example.data.WidgetDisplayMode
import com.example.data.WidgetSettings
import com.example.data.WidgetSizeType
import com.example.widget.SlideshowScheduler
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PhotoWidgetUiState(
    val settings: WidgetSettings = WidgetSettings(),
    val albums: List<AlbumEntity> = emptyList(),
    val allPhotos: List<PhotoEntity> = emptyList(),
    val currentAlbumPhotos: List<PhotoEntity> = emptyList(),
    val activePhoto: PhotoEntity? = null,
    val installedWidgetCount: Int = 0,
    val isImporting: Boolean = false,
    val statusMessage: String? = null
) {
    val selectedAlbum: AlbumEntity?
        get() = albums.find { it.id == settings.selectedAlbumId } ?: albums.firstOrNull()

    val totalPhotoCount: Int
        get() = allPhotos.size

    val albumPhotoCounts: Map<Long, Int>
        get() = allPhotos.groupingBy { it.albumId }.eachCount()
}

class PhotoWidgetViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = PhotoDatabase.getInstance(appContext)
    private val preferencesManager = PreferencesManager(appContext)
    private val repository = PhotoRepository(appContext, database.photoDao(), preferencesManager)

    private val isImportingFlow = MutableStateFlow(false)
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val installedCountFlow = MutableStateFlow(0)

    val uiState: StateFlow<PhotoWidgetUiState> = combine(
        preferencesManager.settingsFlow,
        repository.albumsFlow,
        repository.allPhotosFlow,
        isImportingFlow,
        statusMessageFlow
    ) { settings, albums, allPhotos, isImporting, statusMsg ->
        val effectiveAlbumId = if (albums.any { it.id == settings.selectedAlbumId }) {
            settings.selectedAlbumId
        } else {
            albums.firstOrNull()?.id ?: settings.selectedAlbumId
        }

        val currentPhotos = allPhotos
            .filter { it.albumId == effectiveAlbumId }
            .sortedWith(compareBy<PhotoEntity> { it.sortOrder }.thenBy { it.addedAt })

        val activePhoto = when (settings.displayMode) {
            WidgetDisplayMode.MANUAL -> {
                currentPhotos.find { it.id == settings.manualPhotoId }
                    ?: currentPhotos.find { it.id == settings.currentDisplayedPhotoId }
                    ?: currentPhotos.firstOrNull()
            }
            WidgetDisplayMode.AUTOMATIC -> {
                currentPhotos.find { it.id == settings.currentDisplayedPhotoId }
                    ?: currentPhotos.firstOrNull()
            }
        }

        PhotoWidgetUiState(
            settings = settings.copy(selectedAlbumId = effectiveAlbumId),
            albums = albums,
            allPhotos = allPhotos,
            currentAlbumPhotos = currentPhotos,
            activePhoto = activePhoto,
            installedWidgetCount = installedCountFlow.value,
            isImporting = isImporting,
            statusMessage = statusMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PhotoWidgetUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            refreshInstalledWidgetCount()
            SlideshowScheduler.syncSchedule(appContext)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun refreshInstalledWidgetCount() {
        installedCountFlow.value = WidgetUpdater.getInstalledWidgetCount(appContext)
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    fun importPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isImportingFlow.value = true
            try {
                val albumId = uiState.value.selectedAlbum?.id ?: 1L
                val count = repository.importPhotosFromUris(albumId, uris)
                if (count > 0) {
                    statusMessageFlow.value = "Added $count photo${if (count > 1) "s" else ""} to ${uiState.value.selectedAlbum?.name ?: "Album"}"
                    WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
                } else {
                    statusMessageFlow.value = "Could not load selected image"
                }
            } finally {
                isImportingFlow.value = false
            }
        }
    }

    fun selectAlbum(albumId: Long) {
        viewModelScope.launch {
            preferencesManager.setSelectedAlbumId(albumId)
            val photos = uiState.value.allPhotos.filter { it.albumId == albumId }.sortedBy { it.sortOrder }
            val firstPhotoId = photos.firstOrNull()?.id ?: -1L
            if (firstPhotoId > 0L) {
                preferencesManager.setCurrentDisplayedPhotoId(firstPhotoId)
                if (uiState.value.settings.displayMode == WidgetDisplayMode.MANUAL) {
                    preferencesManager.setManualPhotoId(firstPhotoId)
                }
            }
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun createAlbum(name: String, subtitle: String) {
        viewModelScope.launch {
            val newId = repository.createAlbum(name, subtitle)
            preferencesManager.setSelectedAlbumId(newId)
            statusMessageFlow.value = "Album \"${name.trim()}\" created"
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun renameAlbum(album: AlbumEntity, newName: String) {
        viewModelScope.launch {
            repository.renameAlbum(album, newName)
            statusMessageFlow.value = "Album renamed"
        }
    }

    fun deleteAlbum(albumId: Long) {
        viewModelScope.launch {
            repository.deleteAlbum(albumId)
            statusMessageFlow.value = "Album updated"
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun selectManualPhoto(photo: PhotoEntity) {
        viewModelScope.launch {
            preferencesManager.setManualPhotoId(photo.id)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun deletePhoto(photo: PhotoEntity) {
        viewModelScope.launch {
            repository.deletePhoto(photo)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun movePhotoOrder(photo: PhotoEntity, direction: Int) {
        viewModelScope.launch {
            repository.movePhoto(photo.albumId, photo.id, direction)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun setDisplayMode(mode: WidgetDisplayMode) {
        viewModelScope.launch {
            preferencesManager.setDisplayMode(mode)
            SlideshowScheduler.syncSchedule(appContext)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun setSlideshowEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setSlideshowEnabled(enabled)
            SlideshowScheduler.syncSchedule(appContext)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun setSlideshowInterval(interval: SlideshowInterval) {
        viewModelScope.launch {
            preferencesManager.setSlideshowInterval(interval)
            SlideshowScheduler.syncSchedule(appContext)
            statusMessageFlow.value = "Interval set to ${interval.shortLabel}"
        }
    }

    fun setSlideshowOrder(order: SlideshowOrder) {
        viewModelScope.launch {
            preferencesManager.setSlideshowOrder(order)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun setCornerRadiusDp(radiusDp: Int) {
        viewModelScope.launch {
            preferencesManager.setCornerRadiusDp(radiusDp)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun setScaleMode(scaleMode: ImageScaleMode) {
        viewModelScope.launch {
            preferencesManager.setScaleMode(scaleMode)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun setCropAlignment(alignment: ImageCropAlignment) {
        viewModelScope.launch {
            preferencesManager.setCropAlignment(alignment)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun setPhotoTransition(transition: PhotoTransition) {
        viewModelScope.launch {
            preferencesManager.setPhotoTransition(transition)
        }
    }

    fun setShowQuickNextButton(show: Boolean) {
        viewModelScope.launch {
            preferencesManager.setShowQuickNextButton(show)
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
        }
    }

    fun setPreviewSize(sizeType: WidgetSizeType) {
        viewModelScope.launch {
            preferencesManager.setPreviewSize(sizeType)
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            preferencesManager.setThemeMode(themeMode)
        }
    }

    fun advanceToNextPhotoNow() {
        viewModelScope.launch {
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = true)
            refreshInstalledWidgetCount()
        }
    }

    fun forceRefreshWidgets() {
        viewModelScope.launch {
            WidgetUpdater.updateAllWidgets(appContext, advanceToNext = false)
            SlideshowScheduler.syncSchedule(appContext)
            refreshInstalledWidgetCount()
            statusMessageFlow.value = "Home Screen widgets synced"
        }
    }

    fun requestPinWidgetToHomeScreen(sizeType: WidgetSizeType) {
        val requested = WidgetUpdater.requestPinWidget(appContext, sizeType)
        statusMessageFlow.value = if (requested) {
            "Confirm adding ${sizeType.label} (${sizeType.gridLabel}) widget on Home Screen"
        } else {
            "Long-press your Home Screen → Widgets → Photo Widget (${sizeType.gridLabel})"
        }
        refreshInstalledWidgetCount()
    }
}
