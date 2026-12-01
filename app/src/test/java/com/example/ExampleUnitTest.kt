package com.example

import com.example.data.AlbumEntity
import com.example.data.ImageCropAlignment
import com.example.data.ImageScaleMode
import com.example.data.PhotoEntity
import com.example.data.PhotoTransition
import com.example.data.SlideshowInterval
import com.example.data.SlideshowOrder
import com.example.data.WidgetDisplayMode
import com.example.data.WidgetSettings
import com.example.data.WidgetSizeType
import com.example.ui.PhotoWidgetUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `verify slideshow intervals cover all 7 requested options`() {
        val expectedMinutes = listOf(5L, 15L, 30L, 60L, 360L, 720L, 1440L)
        val actualMinutes = SlideshowInterval.entries.map { it.minutes }
        assertEquals(expectedMinutes, actualMinutes)

        assertEquals(SlideshowInterval.MIN_5, SlideshowInterval.fromMinutes(5))
        assertEquals(SlideshowInterval.MIN_15, SlideshowInterval.fromMinutes(15))
        assertEquals(SlideshowInterval.MIN_30, SlideshowInterval.fromMinutes(30))
        assertEquals(SlideshowInterval.HOUR_1, SlideshowInterval.fromMinutes(60))
        assertEquals(SlideshowInterval.HOUR_6, SlideshowInterval.fromMinutes(360))
        assertEquals(SlideshowInterval.HOUR_12, SlideshowInterval.fromMinutes(720))
        assertEquals(SlideshowInterval.HOUR_24, SlideshowInterval.fromMinutes(1440))
    }

    @Test
    fun `verify widget sizes and UI state calculations`() {
        assertEquals("2×2", WidgetSizeType.SMALL.gridLabel)
        assertEquals("4×2", WidgetSizeType.MEDIUM.gridLabel)
        assertEquals("4×4", WidgetSizeType.LARGE.gridLabel)

        val albums = listOf(
            AlbumEntity(id = 1L, name = "Memories"),
            AlbumEntity(id = 2L, name = "Minimal & Travel")
        )
        val photos = listOf(
            PhotoEntity(id = 10L, albumId = 1L, localFilePath = "/tmp/a.jpg", originalUri = "uri://a", title = "A", sortOrder = 0),
            PhotoEntity(id = 11L, albumId = 1L, localFilePath = "/tmp/b.jpg", originalUri = "uri://b", title = "B", sortOrder = 1),
            PhotoEntity(id = 20L, albumId = 2L, localFilePath = "/tmp/c.jpg", originalUri = "uri://c", title = "C", sortOrder = 0)
        )
        val settings = WidgetSettings(
            selectedAlbumId = 1L,
            displayMode = WidgetDisplayMode.MANUAL,
            manualPhotoId = 11L,
            cornerRadiusDp = 24,
            scaleMode = ImageScaleMode.FILL,
            cropAlignment = ImageCropAlignment.CENTER,
            transition = PhotoTransition.CROSSFADE,
            order = SlideshowOrder.SEQUENTIAL
        )

        val state = PhotoWidgetUiState(
            settings = settings,
            albums = albums,
            allPhotos = photos,
            currentAlbumPhotos = photos.filter { it.albumId == 1L },
            activePhoto = photos[1]
        )

        assertEquals(3, state.totalPhotoCount)
        assertEquals(2, state.albumPhotoCounts[1L])
        assertEquals(1, state.albumPhotoCounts[2L])
        assertNotNull(state.selectedAlbum)
        assertEquals("Memories", state.selectedAlbum?.name)
    }
}
