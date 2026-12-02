package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.example.data.WidgetSizeType
import com.example.widget.WidgetUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Photo Widget", appName)
    }

    @Test
    fun `resolveTargetPixelSize uses portrait minWidth x maxHeight and preserves aspect ratio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 300)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)
        }

        context.resources.configuration.orientation = Configuration.ORIENTATION_PORTRAIT
        val (wPortrait, hPortrait) = WidgetUpdater.resolveTargetPixelSize(context, WidgetSizeType.SMALL, options)
        assertTrue("Expected portrait height > width, got ${wPortrait}x${hPortrait}", hPortrait > wPortrait)

        context.resources.configuration.orientation = Configuration.ORIENTATION_LANDSCAPE
        val (wLand, hLand) = WidgetUpdater.resolveTargetPixelSize(context, WidgetSizeType.SMALL, options)
        assertTrue("Expected landscape width > height, got ${wLand}x${hLand}", wLand > hLand)
    }

    @Test
    fun `dpToTargetPx caps max side while preserving aspect ratio`() {
        val (w, h) = WidgetUpdater.dpToTargetPx(widthDp = 400f, heightDp = 200f, density = 3f)
        assertEquals(960, w)
        assertEquals(480, h)
    }
}
