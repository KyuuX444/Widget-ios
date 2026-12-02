package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.BitmapOptimizer
import com.example.data.PhotoDatabase
import com.example.data.PhotoEntity
import com.example.data.PhotoRepository
import com.example.data.PreferencesManager
import com.example.data.WidgetSettings
import com.example.data.WidgetSizeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

object WidgetUpdater {

    const val ACTION_NEXT_PHOTO = "com.example.widget.ACTION_NEXT_PHOTO"
    const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"

    /**
     * Updates all installed Small (2x2), Medium (4x2), and Large (4x4) Photo Widgets on the Home Screen.
     */
    suspend fun updateAllWidgets(
        context: Context,
        advanceToNext: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val database = PhotoDatabase.getInstance(appContext)
        val preferencesManager = PreferencesManager(appContext)
        val repository = PhotoRepository(appContext, database.photoDao(), preferencesManager)

        repository.ensureSeeded()
        val activePhoto = repository.resolveActivePhoto(advanceToNext = advanceToNext)
        val settings = preferencesManager.getSettingsSnapshot()

        val appWidgetManager = AppWidgetManager.getInstance(appContext)

        val providers = listOf(
            SmallPhotoWidgetProvider::class.java to WidgetSizeType.SMALL,
            MediumPhotoWidgetProvider::class.java to WidgetSizeType.MEDIUM,
            LargePhotoWidgetProvider::class.java to WidgetSizeType.LARGE
        )

        for ((providerClass, sizeType) in providers) {
            val componentName = ComponentName(appContext, providerClass)
            val widgetIds = runCatching {
                appWidgetManager.getAppWidgetIds(componentName)
            }.getOrDefault(IntArray(0))

            for (appWidgetId in widgetIds) {
                val options = runCatching {
                    appWidgetManager.getAppWidgetOptions(appWidgetId)
                }.getOrNull()
                updateSingleWidget(
                    context = appContext,
                    appWidgetManager = appWidgetManager,
                    appWidgetId = appWidgetId,
                    sizeType = sizeType,
                    options = options,
                    activePhoto = activePhoto,
                    settings = settings,
                    providerClass = providerClass
                )
            }
        }
    }

    /**
     * Updates a specific widget instance (e.g., when resized or freshly placed).
     */
    suspend fun updateWidgetIds(
        context: Context,
        appWidgetIds: IntArray,
        sizeType: WidgetSizeType,
        providerClass: Class<*>
    ) = withContext(Dispatchers.IO) {
        if (appWidgetIds.isEmpty()) return@withContext
        val appContext = context.applicationContext
        val database = PhotoDatabase.getInstance(appContext)
        val preferencesManager = PreferencesManager(appContext)
        val repository = PhotoRepository(appContext, database.photoDao(), preferencesManager)

        repository.ensureSeeded()
        val activePhoto = repository.resolveActivePhoto(advanceToNext = false)
        val settings = preferencesManager.getSettingsSnapshot()
        val appWidgetManager = AppWidgetManager.getInstance(appContext)

        for (appWidgetId in appWidgetIds) {
            val options = runCatching {
                appWidgetManager.getAppWidgetOptions(appWidgetId)
            }.getOrNull()
            updateSingleWidget(
                context = appContext,
                appWidgetManager = appWidgetManager,
                appWidgetId = appWidgetId,
                sizeType = sizeType,
                options = options,
                activePhoto = activePhoto,
                settings = settings,
                providerClass = providerClass
            )
        }
    }

    private suspend fun updateSingleWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        sizeType: WidgetSizeType,
        options: Bundle?,
        activePhoto: PhotoEntity?,
        settings: WidgetSettings,
        providerClass: Class<*>
    ) {
        val density = context.resources.displayMetrics.density

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sizes = getAppWidgetSizes(options)
            if (!sizes.isNullOrEmpty()) {
                val sizeMap = LinkedHashMap<SizeF, RemoteViews>(sizes.size)
                for (size in sizes) {
                    if (size.width > 0f && size.height > 0f) {
                        val (wPx, hPx) = dpToTargetPx(size.width, size.height, density)
                        sizeMap[size] = buildRemoteViewsForSize(
                            context = context,
                            appWidgetId = appWidgetId,
                            activePhoto = activePhoto,
                            settings = settings,
                            providerClass = providerClass,
                            targetWidthPx = wPx,
                            targetHeightPx = hPx
                        )
                    }
                }
                if (sizeMap.isNotEmpty()) {
                    appWidgetManager.updateAppWidget(appWidgetId, RemoteViews(sizeMap))
                    return
                }
            }
        }

        val (targetWidthPx, targetHeightPx) = resolveTargetPixelSize(context, sizeType, options)
        val views = buildRemoteViewsForSize(
            context = context,
            appWidgetId = appWidgetId,
            activePhoto = activePhoto,
            settings = settings,
            providerClass = providerClass,
            targetWidthPx = targetWidthPx,
            targetHeightPx = targetHeightPx
        )
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private suspend fun buildRemoteViewsForSize(
        context: Context,
        appWidgetId: Int,
        activePhoto: PhotoEntity?,
        settings: WidgetSettings,
        providerClass: Class<*>,
        targetWidthPx: Int,
        targetHeightPx: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_photo)

        // Open MainActivity when tapping the photo or empty container
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            appWidgetId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_image, openAppPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_empty_container, openAppPendingIntent)

        // Next photo broadcast action when tapping the subtle corner refresh button
        val nextIntent = Intent(context, providerClass).apply {
            action = ACTION_NEXT_PHOTO
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val nextPendingIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId + 10000,
            nextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_next, nextPendingIntent)

        if (activePhoto != null) {
            val bitmap = BitmapOptimizer.renderWidgetBitmap(
                context = context,
                localFilePath = activePhoto.localFilePath,
                targetWidthPx = targetWidthPx,
                targetHeightPx = targetHeightPx,
                cornerRadiusDp = settings.cornerRadiusDp,
                scaleMode = settings.scaleMode,
                cropAlignment = settings.cropAlignment
            )

            if (bitmap != null) {
                views.setViewVisibility(R.id.widget_empty_container, View.GONE)
                views.setViewVisibility(R.id.widget_image, View.VISIBLE)
                views.setImageViewBitmap(R.id.widget_image, bitmap)
                views.setViewVisibility(
                    R.id.widget_btn_next,
                    if (settings.showQuickNextButton) View.VISIBLE else View.GONE
                )
            } else {
                views.setViewVisibility(R.id.widget_image, View.GONE)
                views.setViewVisibility(R.id.widget_btn_next, View.GONE)
                views.setViewVisibility(R.id.widget_empty_container, View.VISIBLE)
            }
        } else {
            views.setViewVisibility(R.id.widget_image, View.GONE)
            views.setViewVisibility(R.id.widget_btn_next, View.GONE)
            views.setViewVisibility(R.id.widget_empty_container, View.VISIBLE)
        }

        return views
    }

    @Suppress("DEPRECATION")
    private fun getAppWidgetSizes(options: Bundle?): ArrayList<SizeF>? {
        if (options == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        } else {
            options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        }
    }

    internal fun resolveTargetPixelSize(
        context: Context,
        sizeType: WidgetSizeType,
        options: Bundle?
    ): Pair<Int, Int> {
        val density = context.resources.displayMetrics.density
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        val minWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val maxWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0) ?: 0
        val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val maxHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0

        // Android reports portrait as (minWidth, maxHeight) and landscape as (maxWidth, minHeight)
        val widthDp = if (isLandscape) {
            if (maxWidthDp > 0) maxWidthDp else minWidthDp
        } else {
            if (minWidthDp > 0) minWidthDp else maxWidthDp
        }
        val heightDp = if (isLandscape) {
            if (minHeightDp > 0) minHeightDp else maxHeightDp
        } else {
            if (maxHeightDp > 0) maxHeightDp else minHeightDp
        }

        if (widthDp > 40 && heightDp > 40) {
            return dpToTargetPx(widthDp.toFloat(), heightDp.toFloat(), density)
        }

        return sizeType.targetWidthPx to sizeType.targetHeightPx
    }

    internal fun dpToTargetPx(
        widthDp: Float,
        heightDp: Float,
        density: Float
    ): Pair<Int, Int> {
        val rawW = (widthDp * density).roundToInt().coerceAtLeast(1)
        val rawH = (heightDp * density).roundToInt().coerceAtLeast(1)
        val maxAllowedSide = 960
        val maxCurrentSide = maxOf(rawW, rawH)
        return if (maxCurrentSide > maxAllowedSide) {
            val scale = maxAllowedSide.toFloat() / maxCurrentSide.toFloat()
            (rawW * scale).roundToInt().coerceAtLeast(160) to
                (rawH * scale).roundToInt().coerceAtLeast(160)
        } else {
            rawW.coerceAtLeast(160) to rawH.coerceAtLeast(160)
        }
    }

    /**
     * Queries how many active widgets are currently placed on the user's Home Screen.
     */
    fun getInstalledWidgetCount(context: Context): Int {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val classes = listOf(
            SmallPhotoWidgetProvider::class.java,
            MediumPhotoWidgetProvider::class.java,
            LargePhotoWidgetProvider::class.java
        )
        return classes.sumOf { cls ->
            runCatching {
                appWidgetManager.getAppWidgetIds(ComponentName(context, cls)).size
            }.getOrDefault(0)
        }
    }

    /**
     * Requests the Android Launcher to pin the selected widget size (Small 2x2, Medium 4x2, Large 4x4)
     * directly onto the user's Home Screen (supported on Android 8.0+ / API 26+).
     */
    fun requestPinWidget(context: Context, sizeType: WidgetSizeType): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) return false

        val providerClass = when (sizeType) {
            WidgetSizeType.SMALL -> SmallPhotoWidgetProvider::class.java
            WidgetSizeType.MEDIUM -> MediumPhotoWidgetProvider::class.java
            WidgetSizeType.LARGE -> LargePhotoWidgetProvider::class.java
        }
        val provider = ComponentName(context, providerClass)
        return runCatching {
            appWidgetManager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }
}
