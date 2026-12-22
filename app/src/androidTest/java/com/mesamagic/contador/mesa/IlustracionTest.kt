package com.mesamagic.contador.mesa

import android.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.mesamagic.contador.cartas.PAGINA_DE_ACCESO
import com.mesamagic.contador.cartas.Respuesta
import com.mesamagic.contador.cartas.arte
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.ajustar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class IlustracionTest {
    @get:Rule val app = createComposeRule()
    private val red = redDePrueba()

    private fun hay(jugador: Int) =
        app.onAllNodes(hasContentDescription("Ilustración de Artista $jugador")).fetchSemanticsNodes().isNotEmpty()

    private fun esperar(jugador: Int) = app.waitUntil("Jugador $jugador sin ilustración", 5000) { hay(jugador) }
    private fun tocar(texto: String) = app.onNodeWithText(texto).performTouchInput { click() }

    /** Si en ese punto de la maqueta se ve la ilustración de prueba, que es magenta, a plena luz o atenuada. */
    private fun magenta(x: Int, y: Int): Boolean {
        app.waitForIdle()
        val foto = app.onNodeWithTag("lienzo").captureToImage().asAndroidBitmap()
        val c = foto.getPixel(x * foto.width / 1280, y * foto.height / 800)
        return Color.red(c) > 160 && Color.green(c) < 40 && abs(Color.red(c) - Color.blue(c)) < 12
    }

    @Test fun llenaElCristalPeroNoLaRepisa() {
        app.mesa(partida(4).conCartas(0, 2), red)
        esperar(1)
        esperar(3)
        // Jugador 1, abajo a la derecha: las dos esquinas de arriba y la de abajo, junto al borde.
        for ((x, y) in listOf(840 to 440, 1270 to 440, 1270 to 638)) assertTrue("$x, $y", magenta(x, y))
        assertFalse("La repisa", magenta(1270, 660))
        assertFalse("Jugador 2 no tiene", magenta(10, 440))
        assertTrue("Jugador 3, girado y sin el turno", magenta(10, 355))
        assertFalse(hay(2))
        app.vidas(1, "40")
    }

    @Test fun alCaerVuelveElCristalYAlDeshacerLaIlustracion() {
        app.mesa(partida(4).conCartas(0).ajustar(0, VIDA, -39, 0), red)
        esperar(1)
        app.pulsar("Restar 1 vida a Jugador 1")
        app.vidas(1, "0")
        assertFalse(hay(1))
        assertFalse(magenta(1270, 440))
        tocar("Deshacer")
        app.vidas(1, "1")
        assertTrue(hay(1))
        assertTrue(magenta(1270, 440))
        assertEquals("No se descarga otra vez", 1, red.pedidas.size)
    }

    @Test fun seQuitaYSePoneConLaPartidaEnCurso() {
        app.mesa(partida(4).conCartas(0), red)
        esperar(1)
        tocar("Nueva partida")
        app.pulsar("Sin ilustraciones")
        tocar("Volver")
        assertFalse(hay(1))
        assertFalse(magenta(1270, 440))
        tocar("Nueva partida")
        app.pulsar("Con ilustraciones")
        tocar("Volver")
        esperar(1)
    }

    @Test fun volverDelHistorialNoLaCargaOtraVez() {
        app.mesa(partida(4).conCartas(0), red)
        esperar(1)
        tocar("Historial")
        app.onNodeWithTag("vida1").assertDoesNotExist()
        app.mainClock.autoAdvance = false
        tocar("Volver a la mesa")
        app.mainClock.advanceTimeByFrame()
        app.mainClock.advanceTimeByFrame()
        assertTrue(hay(1))
    }

    @Test fun sinConexionSeJuegaIgualYApareceCuandoVuelve() {
        red.responder = { PAGINA_DE_ACCESO }
        app.mesa(partida(4).conCartas(0), red)
        app.pulsar("Restar 1 vida a Jugador 1")
        app.vidas(1, "39")
        app.waitUntil(5000) { red.pedidas.isNotEmpty() }
        assertFalse(hay(1))
        red.responder = { Respuesta(200, jpeg(MAGENTA)) }
        app.waitUntil(5000) {
            app.mainClock.advanceTimeBy(31_000)
            hay(1)
        }
        assertEquals(arte(1).url, red.pedidas.last())
    }

    @Test fun laQueYaNoExisteNoSePideMas() {
        red.responder = { Respuesta(404) }
        app.mesa(partida(4).conCartas(0), red)
        app.waitUntil(5000) { red.pedidas.isNotEmpty() }
        repeat(5) { app.mainClock.advanceTimeBy(31_000); Thread.sleep(50) }
        assertEquals(1, red.pedidas.size)
        app.onNodeWithContentDescription("Restar 1 vida a Jugador 1").assertExists()
    }
}
