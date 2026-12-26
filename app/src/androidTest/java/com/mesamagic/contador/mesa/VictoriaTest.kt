package com.mesamagic.contador.mesa

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.ajustar
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Lo que se ve al ganar. Con el reloj de las animaciones parado, para mirar momentos concretos. */
class VictoriaTest {
    @get:Rule val app = createComposeRule()

    private fun seCelebra() = app.onNodeWithTag("cristales").assertExists()
    private fun noSeCelebra() {
        app.onNodeWithTag("cristales").assertDoesNotExist()
        app.onNodeWithTag("victoria1", useUnmergedTree = true).assertDoesNotExist()
        app.onNodeWithTag("victoria2", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun seCelebraAlQuedarUnoSolo() {
        app.mesa(partida(3).cae(2).ajustar(1, VIDA, -40, 0))
        app.waitForIdle()
        app.mainClock.autoAdvance = false
        app.mainClock.advanceTimeBy(500)
        noSeCelebra()
        app.pulsar("Jugador 2 ha perdido")
        app.mainClock.advanceTimeBy(1500)
        seCelebra()
        app.onNodeWithTag("victoria1", useUnmergedTree = true).assertIsDisplayed()
        app.onNodeWithTag("oro1", useUnmergedTree = true).assertExists()
        app.onNodeWithTag("oro2", useUnmergedTree = true).assertDoesNotExist()
        app.mainClock.advanceTimeBy(6000)
        noSeCelebra()
        app.vidas(1, "40")
        app.onNodeWithTag("oro1", useUnmergedTree = true).assertExists()
    }

    /** Alguien se ha equivocado al contestar: se quita al momento, y si vuelve a pasar, se celebra otra vez. */
    @Test fun alDeshacerSeQuita() {
        app.mesa(partida(2).ajustar(1, VIDA, -40, 0))
        app.waitForIdle()
        app.mainClock.autoAdvance = false
        repeat(2) {
            app.pulsar("Jugador 2 ha perdido")
            app.mainClock.advanceTimeBy(1500)
            seCelebra()
            app.pulsar("Deshacer")
            app.mainClock.advanceTimeBy(100)
            noSeCelebra()
            app.onNodeWithTag("oro1", useUnmergedTree = true).assertDoesNotExist()
        }
    }

    @Test fun alAbrirUnaYaGanadaSoloQuedaElMarco() {
        app.mainClock.autoAdvance = false
        app.mesa(partida(2).cae(0))
        app.mainClock.advanceTimeByFrame()
        app.mainClock.advanceTimeByFrame()
        noSeCelebra()
        app.onNodeWithTag("oro2", useUnmergedTree = true).assertExists()
    }

    /** El letrero cabe también en el panel más estrecho, y los cristales no estorban a los toques. */
    @Test fun conSeisEnUnaFila() {
        app.mesa((0..4).fold(partida(6)) { p, i -> if (i == 0) p.ajustar(0, VIDA, -40, 0) else p.cae(i) })
        repeat(2) { app.girarLaMesa() }
        app.waitForIdle()
        app.mainClock.autoAdvance = false
        app.pulsar("Jugador 1 ha perdido")
        app.mainClock.advanceTimeBy(1500)
        val letrero = app.onNodeWithTag("victoria6", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val panel = app.onNodeWithTag("oro6", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("$letrero se sale de $panel", letrero.left >= panel.left && letrero.right <= panel.right)
        assertFalse(letrero.isEmpty)
        app.pulsar("Sumar 1 vida a Jugador 6")
        app.mainClock.advanceTimeByFrame()
        app.vidas(6, "41")
    }
}
