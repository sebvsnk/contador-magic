package com.mesamagic.contador

import android.content.res.Configuration
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ArranqueTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun abreEnHorizontalYLlenaLaPantalla() {
        assertEquals(Configuration.ORIENTATION_LANDSCAPE, app.activity.resources.configuration.orientation)
        val r = app.onNodeWithTag("lienzo").fetchSemanticsNode().size
        assertEquals(2304, r.width)
        assertEquals(1440, r.height)
    }

    @Test fun mantieneLaPantallaEncendida() =
        assertTrue(app.activity.window.attributes.flags and FLAG_KEEP_SCREEN_ON != 0)
}
