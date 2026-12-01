package com.example.data

enum class WidgetSizeType(
    val label: String,
    val gridLabel: String,
    val aspectRatio: Float,
    val targetWidthPx: Int,
    val targetHeightPx: Int
) {
    SMALL("Small", "2×2", 1.0f, 440, 440),
    MEDIUM("Medium", "4×2", 2.12f, 880, 415),
    LARGE("Large", "4×4", 1.0f, 820, 820)
}

enum class WidgetDisplayMode(val label: String, val subtitle: String) {
    MANUAL("Manual", "Static photo chosen by you"),
    AUTOMATIC("Automatic", "Rotates photos on schedule")
}

enum class SlideshowInterval(val minutes: Long, val label: String, val shortLabel: String) {
    MIN_5(5, "Every 5 minutes", "5m"),
    MIN_15(15, "Every 15 minutes", "15m"),
    MIN_30(30, "Every 30 minutes", "30m"),
    HOUR_1(60, "Every 1 hour", "1h"),
    HOUR_6(360, "Every 6 hours", "6h"),
    HOUR_12(720, "Every 12 hours", "12h"),
    HOUR_24(1440, "Every 24 hours", "24h");

    companion object {
        fun fromMinutes(min: Long): SlideshowInterval =
            entries.find { it.minutes == min } ?: MIN_15
    }
}

enum class SlideshowOrder(val label: String) {
    SEQUENTIAL("Sequential"),
    RANDOM("Shuffle")
}

enum class ImageScaleMode(val label: String, val description: String) {
    FILL("Fill", "Edge-to-edge full frame"),
    FIT("Fit", "Preserve full photo inside frame")
}

enum class ImageCropAlignment(val label: String) {
    CENTER("Center"),
    TOP("Top / Face"),
    BOTTOM("Bottom")
}

enum class PhotoTransition(val label: String) {
    CROSSFADE("Crossfade"),
    SUBTLE_ZOOM("Gentle Scale"),
    SMOOTH_SLIDE("Slide"),
    NONE("Instant")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class WidgetSettings(
    val selectedAlbumId: Long = 1L,
    val displayMode: WidgetDisplayMode = WidgetDisplayMode.AUTOMATIC,
    val manualPhotoId: Long = -1L,
    val currentDisplayedPhotoId: Long = -1L,
    val slideshowEnabled: Boolean = true,
    val interval: SlideshowInterval = SlideshowInterval.MIN_15,
    val order: SlideshowOrder = SlideshowOrder.SEQUENTIAL,
    val cornerRadiusDp: Int = 26,
    val scaleMode: ImageScaleMode = ImageScaleMode.FILL,
    val cropAlignment: ImageCropAlignment = ImageCropAlignment.CENTER,
    val transition: PhotoTransition = PhotoTransition.CROSSFADE,
    val showQuickNextButton: Boolean = false,
    val previewSize: WidgetSizeType = WidgetSizeType.MEDIUM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastUpdatedEpochMillis: Long = 0L
)
