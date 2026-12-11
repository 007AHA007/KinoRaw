package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.engine.AnalogPhotoProcessor
import com.example.model.AnalogEffectSettings
import com.example.model.DateStampMode
import com.example.model.FilmStock
import com.example.model.FrameBorderStyle
import com.example.model.LightLeakStyle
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
        assertEquals("Kino Raw", appName)
    }

    @Test
    fun `analog photo processor applies vintage stock grain leaks and 35mm frame`() {
        val src = Bitmap.createBitmap(240, 320, Bitmap.Config.ARGB_8888)
        src.eraseColor(Color.rgb(120, 140, 160))

        val settings = AnalogEffectSettings(
            filmStock = FilmStock.BRUTAL_MONO,
            grainIntensity = 0.6f,
            vignetteIntensity = 0.5f,
            lightLeak = LightLeakStyle.SILVER_HALO,
            dustScratches = 0.4f,
            dateStamp = DateStampMode.RETRO_94,
            frameBorder = FrameBorderStyle.FILM_35MM
        )

        val processed = AnalogPhotoProcessor.processBitmap(
            source = src,
            settings = settings,
            frameNumber = 7,
            maxEdgePx = 640
        )

        assertTrue(processed.width > src.width)
        assertTrue(processed.height > src.height)
        processed.recycle()
        src.recycle()
    }
}
