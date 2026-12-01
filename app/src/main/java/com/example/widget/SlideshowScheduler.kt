package com.example.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.PreferencesManager
import com.example.data.SlideshowInterval
import com.example.data.WidgetDisplayMode
import java.util.concurrent.TimeUnit

object SlideshowScheduler {

    private const val PERIODIC_WORK_NAME = "ios_photo_widget_periodic_slideshow"
    private const val FAST_ONE_TIME_WORK_NAME = "ios_photo_widget_fast_5m_slideshow"

    /**
     * Synchronizes background WorkManager scheduling with the user's current WidgetSettings.
     * Supports all requested intervals: 5m, 15m, 30m, 1h, 6h, 12h, 24h.
     */
    suspend fun syncSchedule(context: Context) {
        val appContext = context.applicationContext
        val preferencesManager = PreferencesManager(appContext)
        val settings = preferencesManager.getSettingsSnapshot()
        val workManager = runCatching { WorkManager.getInstance(appContext) }.getOrNull() ?: return

        val shouldRun = settings.displayMode == WidgetDisplayMode.AUTOMATIC && settings.slideshowEnabled
        if (!shouldRun) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            workManager.cancelUniqueWork(FAST_ONE_TIME_WORK_NAME)
            return
        }

        if (settings.interval == SlideshowInterval.MIN_5) {
            // WorkManager PeriodicWorkRequest has a 15-minute minimum limit in Android OS.
            // To support 5-minute automatic rotation reliably, we chain a 5-minute delayed OneTimeWorkRequest.
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            scheduleNextFiveMinuteTick(workManager)
        } else {
            workManager.cancelUniqueWork(FAST_ONE_TIME_WORK_NAME)
            val periodicRequest = PeriodicWorkRequestBuilder<SlideshowWorker>(
                settings.interval.minutes,
                TimeUnit.MINUTES
            ).build()

            workManager.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                periodicRequest
            )
        }
    }

    internal fun scheduleNextFiveMinuteTick(workManager: WorkManager) {
        val oneTimeRequest = OneTimeWorkRequestBuilder<SlideshowWorker>()
            .setInitialDelay(SlideshowInterval.MIN_5.minutes, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniqueWork(
            FAST_ONE_TIME_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            oneTimeRequest
        )
    }
}

class SlideshowWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val preferencesManager = PreferencesManager(applicationContext)
        val settings = preferencesManager.getSettingsSnapshot()

        if (settings.displayMode == WidgetDisplayMode.AUTOMATIC && settings.slideshowEnabled) {
            WidgetUpdater.updateAllWidgets(
                context = applicationContext,
                advanceToNext = true
            )

            // If on the 5-minute interval, chain the next 5-minute tick automatically
            if (settings.interval == SlideshowInterval.MIN_5) {
                runCatching {
                    val wm = WorkManager.getInstance(applicationContext)
                    SlideshowScheduler.scheduleNextFiveMinuteTick(wm)
                }
            }
        }
        return Result.success()
    }
}
