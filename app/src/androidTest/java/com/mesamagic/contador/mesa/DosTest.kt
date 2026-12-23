package com.mesamagic.contador.mesa

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import com.mesamagic.contador.ANCHO
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.LIBRE
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.pasarTurno
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Las dos mesas de dos jugadores. Las posiciones van en unidades de la tablet en horizontal: 1280 × 800. */
class DosTest {
    @get:Rule val app = createComposeRule()

    private val lienzo get() = app.onNodeWithTag("lienzo").fetchSemanticsNode().boundsInRoot
    private fun enUnidades(r: Rect): Rect = lienzo.let { l ->
        val u = ANCHO / l.width
        Rect((r.left - l.left) * u, (r.top - l.top) * u, (r.right - l.left) * u, (r.bottom - l.top) * u)
    }

    private fun caja(tag: String) = enUnidades(app.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot)
    private fun texto(texto: String) = enUnidades(app.onNodeWithText(texto).fetchSemanticsNode().boundsInRoot)
    private fun que(descripcion: String) = enUnidades(app.onNodeWithContentDescription(descripcion).fetchSemanticsNode().boundsInRoot)

    private fun cerca(x: Int, y: Int, donde: Offset) =
        assertTrue("$donde", (donde - Offset(x.toFloat(), y.toFloat())).getDistance() < 25)

    // La caja del número es más alta que él y el panel la recorta: por eso su centro no es el de las cifras.
    @Test fun enVerticalCadaUnoEstaEnUnExtremoYLaVidaEnElCentro() {
        app.mesa(partida(2))
        cerca(337, 400, caja("vida1").center)
        cerca(943, 400, caja("vida2").center)
        app.toque(378, 650)
        app.toque(378, 650)
        app.toque(585, 150)
        app.vidas(1, "41")
        app.toque(902, 150)
        app.vidas(2, "41")
        app.toque(695, 780)
        app.toque(695, 780)
        app.vidas(2, "39")
        app.vidas(1, "41")
    }

    @Test fun girarLosPoneDeIzquierdaADerecha() {
        val vm = app.mesa(partida(2))
        app.girarLaMesa()
        app.waitForIdle()
        assertFalse(vm.ui.value.vertical)
        cerca(319, 350, caja("vida1").center)
        cerca(961, 350, caja("vida2").center)
        app.toque(560, 500)
        app.toque(700, 500)
        app.vidas(1, "41")
        app.vidas(2, "39")
        app.girarLaMesa()
        app.waitForIdle()
        cerca(337, 400, caja("vida1").center)
    }

    /** Al apagarse, el número se dibuja aparte, y lo que sale de su caja se corta. */
    @Test fun elNumeroDeQuienCaeSeVeEntero() {
        app.mesa(partida(2).ajustar(0, VIDA, -40, 0))
        app.girarLaMesa()
        app.vidas(1, "0")
        app.waitForIdle()
        val imagen = app.onNodeWithTag("lienzo").captureToImage().toPixelMap()
        val u = imagen.width / ANCHO.toFloat()
        // El trazo de abajo del 0, en el centro de su panel.
        val claros = (470..505).count { y -> imagen[(319 * u).toInt(), (y * u).toInt()].luminance() > 0.2f }
        assertTrue("$claros puntos claros", claros > 5)
    }

    @Test fun soloSeGiraConDos() {
        app.mesa(partida(3))
        app.tocarEn("Más opciones de la mesa")
        app.onNodeWithText("Nueva partida").assertIsDisplayed()
        app.onNodeWithText("Girar la mesa").assertDoesNotExist()
        app.tocarEn(app.onNodeWithText("Cerrar"))
        app.onNodeWithText("Pasar turno").assertIsDisplayed()
    }

    @Test fun loAbiertoSigueAbiertoAlGirar() {
        app.mesa(partida(2))
        app.elegir("Pistas", "Jugador 2")
        app.girarLaMesa()
        app.tocarEn("Añadir uno")
        app.tocarEn(app.onNodeWithText("Listo"))
        app.onNodeWithContentDescription("Pistas de Jugador 2: 2").assertIsDisplayed()
    }

    @Test fun elNumeroNoPisaLosSignos() {
        val vm = app.mesa(partida(2))
        for (vuelta in 1..2) {
            for (vida in listOf(100, -20, -100)) {
                vm.tocar(0, VIDA, vida - vm.vida())
                app.vidas(1, "$vida".replace('-', '−'))
                for (signo in listOf("menos1", "mas1")) assertFalse("$vida y $signo", caja("vida1").overlaps(caja(signo)))
            }
            app.girarLaMesa()
        }
    }

    private fun MesaViewModel.vida() = ui.value.partida!!.estado().jugadores[0].vida

    private fun entero(texto: String) {
        val medidas = mutableListOf<TextLayoutResult>()
        app.onNodeWithText(texto).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(medidas)
        val m = medidas.single()
        assertFalse("«$texto» no cabe", m.isLineEllipsized(m.lineCount - 1) || m.getLineRight(m.lineCount - 1) > m.size.width + 1)
        assertFalse("«$texto» pisa el micrófono", texto(texto).overlaps(que("Preguntar al árbitro")))
    }

    @Test fun losTextosDeLaBarraCaben() {
        app.mesa(partida(2, LIBRE).ajustar(1, RADIACION, 13, 0).pasarTurno(1))
        for (vuelta in 1..2) {
            entero("Muele 13 por radiación")
            app.tocarEn("Preguntar al árbitro")
            entero("El árbitro llegará en la próxima versión")
            app.mainClock.advanceTimeBy(4000)
            val botones = listOf(
                "Ronda 1. Turno de Jugador 2", "Deshacer", "Historial", "Moneda y dados", "Más opciones de la mesa", "Preguntar al árbitro",
            ).map(::que) + texto("Pasar turno")
            botones.forEachIndexed { i, a ->
                assertTrue("$a", a.left >= 0 && a.top >= 0 && a.right <= 1280 && a.bottom <= 800)
                for (b in botones.drop(i + 1)) assertFalse("$a y $b", a.overlaps(b))
            }
            app.girarLaMesa()
        }
    }

    @Test fun nuevaPartidaSigueEnHorizontal() {
        app.mesa(partida(2))
        app.irANuevaPartida()
        texto("Empezar con 2 jugadores").run { assertTrue("$this", width > height) }
        val (uno, dos) = listOf(1, 2).map { que("Empieza Jugador $it") }
        assertTrue("$uno y $dos", uno.right <= dos.left)
        assertEquals(uno.top, dos.top, 0.5f)
    }
}
