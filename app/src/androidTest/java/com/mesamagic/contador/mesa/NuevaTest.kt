package com.mesamagic.contador.mesa

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.ajustar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NuevaTest {
    @get:Rule val app = createComposeRule()

    private fun texto(texto: String) = app.onNodeWithText(texto)
    private fun pulsarTexto(texto: String) = texto(texto).performTouchInput { click() }

    /** Un punto del panel de Jugador 3 fuera de sus campos, con cuatro jugadores. */
    private fun tocarSitio3() = app.toque(566, 340)

    @Test fun empezarBrawlDeDos() {
        app.mesa(null)
        pulsarTexto("Brawl")
        app.pulsar("2 jugadores")
        pulsarTexto("Empezar con 2 jugadores")
        app.vidas(1, "25")
        app.vidas(2, "25")
    }

    @Test fun vidasDeCincoEnCinco() {
        app.mesa(null)
        pulsarTexto("Modern")
        repeat(4) { app.pulsar("Bajar 5 vidas") }
        app.onNodeWithTag("vidasIniciales").assertTextEquals("5")
        app.pulsar("Subir 5 vidas")
        app.onNodeWithTag("vidasIniciales").assertTextEquals("10")
    }

    @Test fun comandanteSoloEnCommanderYBrawl() {
        app.mesa(null)
        app.onNodeWithContentDescription("Comandante de Jugador 1").assertIsDisplayed()
        pulsarTexto("Modern")
        app.onNodeWithContentDescription("Comandante de Jugador 1").assertDoesNotExist()
    }

    @Test fun losNombresLleganALaMesa() {
        app.mesa(null)
        app.onNodeWithContentDescription("Nombre de Jugador 1").performTextInput("Maximiliano Alejandro")
        app.onNodeWithContentDescription("Comandante de Jugador 1").performTextInput("Atraxa")
        app.onNodeWithContentDescription("Nombre de Jugador 2").performTextInput("Ana")
        pulsarTexto("Empezar con 4 jugadores")
        app.onNodeWithContentDescription("Nombre de Ana").assertIsDisplayed()
        app.tocarEn("Sumar 1 vida a Ana") // Hasta el primer cambio, a quien empieza se le lee eso, y no su comandante.
        app.onNodeWithContentDescription("Nombre de Maximiliano Alej").assertIsDisplayed()
        texto("Atraxa").assertIsDisplayed()
    }

    @Test fun losNombresNoPasanDeDieciseisLetras() {
        val vm = app.mesa(null)
        app.onNodeWithContentDescription("Nombre de Jugador 1").run {
            performTextInput("ABCDEFGHIJKLMNOP")
            performTextInput("Q")
        }
        pulsarTexto("Empezar con 4 jugadores")
        app.waitForIdle()
        assertEquals("ABCDEFGHIJKLMNOP", vm.ui.value.partida!!.config.jugadores[0].nombre)
    }

    @Test fun marcarQuienEmpieza() {
        app.mesa(null)
        tocarSitio3()
        texto("Empieza").assertIsDisplayed()
        tocarSitio3()
        texto("Empieza").assertDoesNotExist()
        tocarSitio3()
        pulsarTexto("Empezar con 4 jugadores")
        app.onNodeWithContentDescription("Nombre de Jugador 3. Empieza").assertIsDisplayed()
    }

    @Test fun confirmarSiHayUnaEnCurso() {
        app.mesa(partida(2).ajustar(0, VIDA, -3, 0))
        app.irANuevaPartida()
        pulsarTexto("Empezar con 2 jugadores")
        texto("Hay una partida en curso").assertIsDisplayed()
        pulsarTexto("Seguir con ella")
        app.vidas(1, "37")
        app.irANuevaPartida()
        pulsarTexto("Empezar con 2 jugadores")
        pulsarTexto("Empezar otra")
        app.vidas(1, "40")
    }

    @Test fun recuperarLaAnterior() {
        app.mesa(partida(2).ajustar(0, VIDA, -3, 0))
        app.irANuevaPartida()
        texto("Recuperar la anterior").assertDoesNotExist()
        app.pulsar("3 jugadores")
        pulsarTexto("Empezar con 3 jugadores")
        pulsarTexto("Empezar otra")
        app.vidas(3, "40")
        app.irANuevaPartida()
        pulsarTexto("Recuperar la anterior")
        app.waitUntil(3000) { app.onAllNodesWithContentDescription("Moneda y dados").fetchSemanticsNodes().isNotEmpty() }
        app.vidas(1, "37")
        app.onNodeWithTag("vida3").assertDoesNotExist()
    }

    @Test fun volverSoloSiHayPartida() {
        app.mesa(null)
        texto("Volver").assertDoesNotExist()
        pulsarTexto("Empezar con 4 jugadores")
        app.irANuevaPartida()
        pulsarTexto("Volver")
        app.seVeLaMesa()
    }

    /** Con la mesa puesta en una fila, cada uno rellena lo suyo en el lugar en el que va a estar. */
    @Test fun losSitiosVanEnFilaSiLaMesaEstaAsi() {
        app.mesa(partida(6))
        repeat(2) { app.girarLaMesa() }
        app.irANuevaPartida()
        app.tocarEn("Empieza Jugador 6")
        val campos = (1..6).map { app.onNodeWithContentDescription("Comandante de Jugador $it").fetchSemanticsNode().boundsInRoot }
        for ((a, b) in campos.zipWithNext()) assertTrue("$a y $b", a.right < b.left && a.top == b.top)
        for (texto in listOf("Nombre", "Comandante", "Jugador 6", "Empieza")) {
            app.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes().forEach { it.seLeeEntero() }
        }
        app.tocarEn(app.onNodeWithContentDescription("4 jugadores"))
        app.onNodeWithContentDescription("Comandante de Jugador 4").assertIsDisplayed()
    }
}
