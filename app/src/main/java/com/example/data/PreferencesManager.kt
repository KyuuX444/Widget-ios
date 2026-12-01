package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ios_photo_widget_preferences"
)

class PreferencesManager(private val context: Context) {

    companion object {
        private val KEY_SELECTED_ALBUM_ID = longPreferencesKey("selected_album_id")
        private val KEY_DISPLAY_MODE = stringPreferencesKey("display_mode")
        private val KEY_MANUAL_PHOTO_ID = longPreferencesKey("manual_photo_id")
        private val KEY_CURRENT_DISPLAYED_PHOTO_ID = longPreferencesKey("current_displayed_photo_id")
        private val KEY_SLIDESHOW_ENABLED = booleanPreferencesKey("slideshow_enabled")
        private val KEY_INTERVAL_MINUTES = longPreferencesKey("interval_minutes")
        private val KEY_SLIDESHOW_ORDER = stringPreferencesKey("slideshow_order")
        private val KEY_CORNER_RADIUS_DP = intPreferencesKey("corner_radius_dp")
        private val KEY_SCALE_MODE = stringPreferencesKey("scale_mode")
        private val KEY_CROP_ALIGNMENT = stringPreferencesKey("crop_alignment")
        private val KEY_TRANSITION = stringPreferencesKey("transition")
        private val KEY_SHOW_QUICK_NEXT = booleanPreferencesKey("show_quick_next")
        private val KEY_PREVIEW_SIZE = stringPreferencesKey("preview_size")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_LAST_UPDATED_MILLIS = longPreferencesKey("last_updated_millis")
        private val KEY_INITIAL_SEED_DONE = booleanPreferencesKey("initial_seed_done")
    }

    val settingsFlow: Flow<WidgetSettings> = context.widgetDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            mapPreferencesToSettings(prefs)
        }

    suspend fun getSettingsSnapshot(): WidgetSettings {
        return settingsFlow.first()
    }

    suspend fun isInitialSeedDone(): Boolean {
        val prefs = context.widgetDataStore.data.first()
        return prefs[KEY_INITIAL_SEED_DONE] ?: false
    }

    suspend fun markInitialSeedDone(defaultAlbumId: Long, defaultPhotoId: Long) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_INITIAL_SEED_DONE] = true
            if (prefs[KEY_SELECTED_ALBUM_ID] == null) {
                prefs[KEY_SELECTED_ALBUM_ID] = defaultAlbumId
            }
            if ((prefs[KEY_MANUAL_PHOTO_ID] ?: -1L) <= 0L) {
                prefs[KEY_MANUAL_PHOTO_ID] = defaultPhotoId
            }
            if ((prefs[KEY_CURRENT_DISPLAYED_PHOTO_ID] ?: -1L) <= 0L) {
                prefs[KEY_CURRENT_DISPLAYED_PHOTO_ID] = defaultPhotoId
            }
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setSelectedAlbumId(albumId: Long) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_SELECTED_ALBUM_ID] = albumId
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setDisplayMode(mode: WidgetDisplayMode) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_DISPLAY_MODE] = mode.name
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setManualPhotoId(photoId: Long) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_MANUAL_PHOTO_ID] = photoId
            prefs[KEY_CURRENT_DISPLAYED_PHOTO_ID] = photoId
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setCurrentDisplayedPhotoId(photoId: Long) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_CURRENT_DISPLAYED_PHOTO_ID] = photoId
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setSlideshowEnabled(enabled: Boolean) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_SLIDESHOW_ENABLED] = enabled
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setSlideshowInterval(interval: SlideshowInterval) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_INTERVAL_MINUTES] = interval.minutes
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setSlideshowOrder(order: SlideshowOrder) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_SLIDESHOW_ORDER] = order.name
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setCornerRadiusDp(radiusDp: Int) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_CORNER_RADIUS_DP] = radiusDp.coerceIn(0, 44)
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setScaleMode(scaleMode: ImageScaleMode) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_SCALE_MODE] = scaleMode.name
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setCropAlignment(alignment: ImageCropAlignment) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_CROP_ALIGNMENT] = alignment.name
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setPhotoTransition(transition: PhotoTransition) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_TRANSITION] = transition.name
        }
    }

    suspend fun setShowQuickNextButton(show: Boolean) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_SHOW_QUICK_NEXT] = show
            prefs[KEY_LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setPreviewSize(sizeType: WidgetSizeType) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_PREVIEW_SIZE] = sizeType.name
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.widgetDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = themeMode.name
        }
    }

    private fun mapPreferencesToSettings(prefs: Preferences): WidgetSettings {
        val displayMode = runCatching {
            WidgetDisplayMode.valueOf(prefs[KEY_DISPLAY_MODE] ?: WidgetDisplayMode.AUTOMATIC.name)
        }.getOrDefault(WidgetDisplayMode.AUTOMATIC)

        val interval = SlideshowInterval.fromMinutes(
            prefs[KEY_INTERVAL_MINUTES] ?: SlideshowInterval.MIN_15.minutes
        )

        val order = runCatching {
            SlideshowOrder.valueOf(prefs[KEY_SLIDESHOW_ORDER] ?: SlideshowOrder.SEQUENTIAL.name)
        }.getOrDefault(SlideshowOrder.SEQUENTIAL)

        val scaleMode = runCatching {
            ImageScaleMode.valueOf(prefs[KEY_SCALE_MODE] ?: ImageScaleMode.FILL.name)
        }.getOrDefault(ImageScaleMode.FILL)

        val cropAlignment = runCatching {
            ImageCropAlignment.valueOf(prefs[KEY_CROP_ALIGNMENT] ?: ImageCropAlignment.CENTER.name)
        }.getOrDefault(ImageCropAlignment.CENTER)

        val transition = runCatching {
            PhotoTransition.valueOf(prefs[KEY_TRANSITION] ?: PhotoTransition.CROSSFADE.name)
        }.getOrDefault(PhotoTransition.CROSSFADE)

        val previewSize = runCatching {
            WidgetSizeType.valueOf(prefs[KEY_PREVIEW_SIZE] ?: WidgetSizeType.MEDIUM.name)
        }.getOrDefault(WidgetSizeType.MEDIUM)

        val themeMode = runCatching {
            ThemeMode.valueOf(prefs[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        return WidgetSettings(
            selectedAlbumId = prefs[KEY_SELECTED_ALBUM_ID] ?: 1L,
            displayMode = displayMode,
            manualPhotoId = prefs[KEY_MANUAL_PHOTO_ID] ?: -1L,
            currentDisplayedPhotoId = prefs[KEY_CURRENT_DISPLAYED_PHOTO_ID] ?: -1L,
            slideshowEnabled = prefs[KEY_SLIDESHOW_ENABLED] ?: true,
            interval = interval,
            order = order,
            cornerRadiusDp = prefs[KEY_CORNER_RADIUS_DP] ?: 26,
            scaleMode = scaleMode,
            cropAlignment = cropAlignment,
            transition = transition,
            showQuickNextButton = prefs[KEY_SHOW_QUICK_NEXT] ?: false,
            previewSize = previewSize,
            themeMode = themeMode,
            lastUpdatedEpochMillis = prefs[KEY_LAST_UPDATED_MILLIS] ?: 0L
        )
    }
}
