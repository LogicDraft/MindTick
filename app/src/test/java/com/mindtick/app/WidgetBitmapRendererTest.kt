package com.mindtick.app

import android.content.Context
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.mindtick.app.widget.WidgetBitmapRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetBitmapRendererTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun rendersCircularProgressRingForZeroPartialAndFull() {
        val zero = WidgetBitmapRenderer.renderCircularProgressRing(context, 0f)
        val partial = WidgetBitmapRenderer.renderCircularProgressRing(context, 0.6f)
        val full = WidgetBitmapRenderer.renderCircularProgressRing(context, 1f)

        assertEquals(84, zero.width)
        assertEquals(84, zero.height)
        assertEquals(84, partial.width)
        assertEquals(84, full.width)

        assertTrue("Ring bitmap should contain drawn pixels at 60%", countOpaquePixels(partial) > 100)
        assertTrue("Full ring should have more or equal pixels than 0%", countOpaquePixels(full) >= countOpaquePixels(zero))
    }

    @Test
    fun rendersGradientProgressBarWithExpectedDimensionsAndFill() {
        val empty = WidgetBitmapRenderer.renderGradientProgressBar(context, 0f, widthPx = 300, heightPx = 12)
        val threeFifths = WidgetBitmapRenderer.renderGradientProgressBar(context, 0.6f, widthPx = 300, heightPx = 12)

        assertEquals(300, empty.width)
        assertEquals(12, empty.height)
        assertEquals(300, threeFifths.width)
        assertEquals(12, threeFifths.height)

        // Left side of 60% bar should contain bright green fill (high G channel vs R)
        val filledPixel = threeFifths.getPixel(40, 6)
        assertTrue(
            "Expected green gradient pixel at x=40, got alpha=${Color.alpha(filledPixel)} g=${Color.green(filledPixel)} r=${Color.red(filledPixel)}",
            Color.alpha(filledPixel) > 200 && Color.green(filledPixel) > Color.red(filledPixel)
        )
    }

    private fun countOpaquePixels(bitmap: android.graphics.Bitmap): Int {
        var count = 0
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 10) count++
            }
        }
        return count
    }
}
