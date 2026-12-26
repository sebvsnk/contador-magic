package com.mesamagic.contador.mesa

import android.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.TORMENTA
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.LIBRE
import com.mesamagic.contador.juego.Titulo
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.cambiarMomento
import com.mesamagic.contador.juego.tomar
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** En una mesa de verdad nadie avisa a la app de que pasa el turno: ni lo lleva ni lo necesita. */
class SinTurnosTest {
    @get:Rule val app = createComposeRule()

    private fun nodo(descripcion: String) = app.onNodeWithContentDescription(descripcion)
    private fun texto(texto: String) = app.onNodeWithText(texto)
    private fun tocarTexto(texto: String) = app.tocarEn(texto(texto))

    private fun hablaDeTurnos() = SemanticsMatcher("habla de turnos o de rondas") { n ->
        val dice = n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        dice.any { it.contains("turno", ignoreCase = true) || it.contains("ronda", ignoreCase = true) }
    }

    @Test fun laMesaNoHablaDeTurnos() {
        app.mesa(partida(4, LIBRE).cambiarMomento(0).ajustar(1, VIDA, -3, 1))
        app.waitForIdle()
        app.onAllNodes(hablaDeTurnos(), useUnmergedTree = true).assertCountEquals(0)
        app.tocarEn("Historial")
        app.waitForIdle()
        app.onAllNodes(hablaDeTurnos(), useUnmergedTree = true).assertCountEquals(0)
    }

    /** Con todas las ilustraciones magenta, ninguna está atenuada. */
    @Test fun todosLosPanelesTienenLaMismaLuz() {
        app.mesa(partida(4).conCartas(0, 1, 2, 3))
        for (i in 1..4) app.waitUntil(5000) {
            app.onAllNodesWithContentDescription("Ilustración de Artista $i").fetchSemanticsNodes().isNotEmpty()
        }
        app.waitForIdle()
        val foto = app.onNodeWithTag("lienzo").captureToImage().asAndroidBitmap()
        val rojo = listOf(1262 to 480, 20 to 480, 20 to 320, 1262 to 320)
            .map { (x, y) -> Color.red(foto.getPixel(x * foto.width / 1280, y * foto.height / 800)) }
        assertTrue("$rojo", rojo.all { it > 240 })
    }

    @Test fun quienEmpiezaSeLeeHastaElPrimerCambio() {
        app.mesa(partida(4))
        nodo("Nombre de Jugador 1. Empieza").assertIsDisplayed()
        texto("Empieza").assertIsDisplayed()
        app.tocarEn("Sumar 1 vida a Jugador 3")
        texto("Empieza").assertDoesNotExist()
        app.tocarEn("Deshacer")
        nodo("Nombre de Jugador 1. Empieza").assertIsDisplayed()
    }

    @Test fun laRadiacionSeMueleDesdeSuContador() {
        app.mesa(partida(4).ajustar(1, RADIACION, 3, 0).ajustar(2, RADIACION, 5, 0))
        texto("Muele 3 por radiación").assertDoesNotExist()
        app.tocarEn("Radiación de Jugador 2: 3")
        tocarTexto("Muele 3 por radiación")
        texto("¿Cuántas no eran tierra?").assertIsDisplayed()
        repeat(2) { app.tocarEn("Añadir uno") }
        app.onNodeWithTag("molidas").assertTextEquals("2")
        tocarTexto("Listo")
        app.vidas(2, "38")
        app.vidas(3, "40")
        nodo("Radiación de Jugador 2: 1").assertIsDisplayed()
        nodo("Radiación de Jugador 3: 5").assertIsDisplayed()
    }

    @Test fun laTormentaVuelveACeroDeUnToque() {
        app.mesa(partida(4).ajustar(0, TORMENTA, 7, 0))
        app.tocarEn("Tormenta de Jugador 1: 7")
        tocarTexto("Poner a 0")
        texto("Poner a 0").assertDoesNotExist()
        tocarTexto("Listo")
        nodo("Tormenta de Jugador 1: 0").assertIsDisplayed()
        app.tocarEn("Deshacer")
        nodo("Tormenta de Jugador 1: 7").assertIsDisplayed()
    }

    @Test fun siCaeElMonarcaLaCoronaQuedaLibre() {
        val vm = app.mesa(partida(4).tomar(2, Titulo.MONARCA, 0))
        vm.tocar(2, VIDA, -40)
        app.pierde("Jugador 3")
        for (i in listOf(1, 2, 4)) nodo("Pasar a Jugador $i: monarca").assertIsDisplayed()
        app.tocarEn("Pasar a Jugador 4: monarca")
        nodo("Jugador 4 tiene: monarca").assertIsDisplayed()
    }

    @Test fun seSorteaEntreTodos() {
        app.mesa(partida(4))
        app.tocarEn("Moneda y dados")
        texto("Jugador al azar").assertIsDisplayed()
    }
}
