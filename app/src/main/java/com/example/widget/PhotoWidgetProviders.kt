package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.data.WidgetSizeType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class BasePhotoWidgetProvider(
    private val sizeType: WidgetSizeType
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val providerClass = this::class.java
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetUpdater.updateWidgetIds(
                    context = context,
                    appWidgetIds = appWidgetIds,
                    sizeType = sizeType,
                    providerClass = providerClass
                )
                SlideshowScheduler.syncSchedule(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val pendingResult = goAsync()
        val providerClass = this::class.java
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetUpdater.updateWidgetIds(
                    context = context,
                    appWidgetIds = intArrayOf(appWidgetId),
                    sizeType = sizeType,
                    providerClass = providerClass
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                SlideshowScheduler.syncSchedule(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == WidgetUpdater.ACTION_NEXT_PHOTO || action == WidgetUpdater.ACTION_REFRESH_WIDGET) {
            val advance = action == WidgetUpdater.ACTION_NEXT_PHOTO
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    WidgetUpdater.updateAllWidgets(context, advanceToNext = advance)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

/**
 * Small (2x2) iOS-style Photo Widget Provider.
 */
class SmallPhotoWidgetProvider : BasePhotoWidgetProvider(WidgetSizeType.SMALL)

/**
 * Medium (4x2) iOS-style Photo Widget Provider.
 */
class MediumPhotoWidgetProvider : BasePhotoWidgetProvider(WidgetSizeType.MEDIUM)

/**
 * Large (4x4) iOS-style Photo Widget Provider.
 */
class LargePhotoWidgetProvider : BasePhotoWidgetProvider(WidgetSizeType.LARGE)

/**
 * Reschedules automatic slideshow WorkManager tasks and refreshes all widgets after device reboot
 * or app update.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    SlideshowScheduler.syncSchedule(context)
                    WidgetUpdater.updateAllWidgets(context, advanceToNext = false)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
