package com.mesamagic.contador.mesa

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.ajustar
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Con el reloj de las animaciones parado, para mirar fotogramas concretos. */
class MovimientoTest {
    @get:Rule val app = createComposeRule()

    private fun foto() = app.onNodeWithTag("lienzo").captureToImage().asAndroidBitmap()

    @Test fun seCuentaDuranteElEstallido() {
        app.mesa(partida(4).ajustar(1, VIDA, -39, 0))
        app.waitForIdle()
        app.mainClock.autoAdvance = false
        app.pulsar("Restar 1 vida a Jugador 2")
        app.mainClock.advanceTimeBy(100)
        app.onNodeWithTag("esquirlas2").assertDoesNotExist()
        app.pulsar("Jugador 2 ha perdido")
        app.mainClock.advanceTimeBy(100)
        app.vidas(2, "0")
        app.onNodeWithTag("esquirlas2").assertExists()
        app.pulsar("Sumar 1 vida a Jugador 1")
        app.mainClock.advanceTimeByFrame()
        app.vidas(1, "41")
        app.onNodeWithTag("esquirlas2").assertExists()
        app.mainClock.advanceTimeBy(1500)
        app.onNodeWithTag("esquirlas2").assertDoesNotExist()
    }

    @Test fun nadaSeAnimaAlAbrirUnaPartidaGuardada() {
        app.mainClock.autoAdvance = false
        app.mesa(partida(4).cae(1).ajustar(2, VIDA, -36, 0))
        app.mainClock.advanceTimeByFrame()
        app.onNodeWithTag("esquirlas2").assertDoesNotExist()
        // La ventana acaba de abrirse: hasta que no se ha dibujado una vez no se puede fotografiar.
        InstrumentationRegistry.getInstrumentation().uiAutomation.waitForIdle(300, 5000)
        val primera = foto()
        app.mainClock.advanceTimeBy(1500)
        assertTrue("La mesa cambia después de abrirse", primera.sameAs(foto()))
    }

    @Test fun laPartidaNuevaSeEnciende() {
        app.mesa(null)
        app.waitForIdle()
        app.mainClock.autoAdvance = false
        app.onNodeWithText("Empezar con 4 jugadores").performTouchInput { click() }
        app.mainClock.advanceTimeByFrame()
        app.mainClock.advanceTimeByFrame()
        app.vidas(1, "40")
        val primera = foto()
        app.mainClock.advanceTimeBy(1500)
        assertFalse("Los cristales no se encienden", primera.sameAs(foto()))
    }
}
