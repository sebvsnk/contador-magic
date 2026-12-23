package com.mesamagic.contador.mesa

import android.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import com.mesamagic.contador.ANCHO
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.juego.Azar
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.LIBRE
import com.mesamagic.contador.juego.Tirada
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.pasarTurno
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val VACIO = "Elige qué lanzar"

class TirarTest {
    @get:Rule val app = createComposeRule()

    private val MesaViewModel.tiradas get() = ui.value.partida!!.cambios.filterIsInstance<Tirada>()

    private fun abrir() = app.tocarEn("Moneda y dados")
    private fun texto(texto: String) = app.onNodeWithText(texto)
    private fun resultado(que: String) = app.onNodeWithContentDescription("$que. Lanzar otra vez")
    private fun dado(caras: Int) = "Lanzar un dado de $caras"

    private fun caja(r: Rect): Rect {
        val l = app.onNodeWithTag("lienzo").fetchSemanticsNode().boundsInRoot
        val u = ANCHO / l.width
        return Rect((r.left - l.left) * u, (r.top - l.top) * u, (r.right - l.left) * u, (r.bottom - l.top) * u)
    }

    private fun moneda(t: Tirada) = if (t.resultado == 1) "Cara" else "Sello"

    @Test fun seVeLoQueQuedaApuntadoEnLasTresMesas() {
        val vm = app.mesa(partida(2))
        repeat(2) {
            abrir()
            app.onNodeWithContentDescription(VACIO).assertIsDisplayed()
            app.tocarEn(texto("Moneda"))
            resultado(moneda(vm.tiradas.last())).assertIsDisplayed()
            app.tocarEn(dado(20))
            assertEquals(Azar.D20, vm.tiradas.last().que)
            resultado("${vm.tiradas.last().resultado}").assertIsDisplayed()
            app.tocarEn(texto("Cerrar"))
            app.tocarEn("Girar la mesa")
        }
        assertEquals(4, vm.tiradas.size)
    }

    @Test fun tocarElResultadoTiraOtraVez() {
        val vm = app.mesa(partida(4))
        abrir()
        app.tocarEn(VACIO)
        assertEquals("Sin elegir qué, no se tira", 0, vm.tiradas.size)
        app.tocarEn(dado(6))
        app.tocarEn(resultado("${vm.tiradas.last().resultado}"))
        assertEquals(listOf(Azar.D6, Azar.D6), vm.tiradas.map { it.que })
        resultado("${vm.tiradas.last().resultado}").assertIsDisplayed()
    }

    @Test fun unDobleToqueEsUnaSolaTirada() {
        val vm = app.mesa(partida(4))
        abrir()
        app.waitForIdle()
        val donde = caja(app.onNodeWithContentDescription(dado(20)).fetchSemanticsNode().boundsInRoot).center
        app.enMesa {
            repeat(3) {
                click(punto(donde.x.toInt(), donde.y.toInt()))
                advanceEventTime(90)
            }
        }
        app.waitForIdle()
        assertEquals(1, vm.tiradas.size)
    }

    @Test fun mientrasGiraNoSeSabeElResultado() {
        val vm = app.mesa(partida(4))
        abrir()
        app.waitForIdle()
        val rival = app.onNodeWithText("Rival al azar")
        app.mainClock.autoAdvance = false
        app.tocarEn(rival)
        app.mainClock.advanceTimeBy(200)
        assertEquals(1, vm.tiradas.size)
        app.onNodeWithContentDescription("Girando").assertIsDisplayed()
        app.mainClock.advanceTimeBy(1000)
        resultado("Jugador ${vm.tiradas.last().resultado + 1}").assertIsDisplayed()
    }

    @Test fun cerrarDevuelveLaBarraYOlvidaElResultado() {
        app.mesa(partida(4))
        abrir()
        app.onAllNodesWithText("Pasar turno").assertCountEquals(0)
        app.tocarEn(dado(8))
        app.tocarEn(texto("Cerrar"))
        texto("Pasar turno").assertIsDisplayed()
        app.onNodeWithContentDescription("Preguntar al árbitro").assertIsDisplayed()
        abrir()
        app.onNodeWithContentDescription(VACIO).assertIsDisplayed()
    }

    @Test fun rivalSoloSiHayEntreQuienElegir() {
        val vm = app.mesa(partida(3))
        abrir()
        texto("Rival al azar").assertIsDisplayed()
        vm.tocar(2, VIDA, -40)
        texto("Rival al azar").assertDoesNotExist()
        texto("Moneda").assertIsDisplayed()
    }

    @Test fun conDosNoHayRivalAlAzar() {
        app.mesa(partida(2))
        abrir()
        texto("Moneda").assertIsDisplayed()
        texto("Rival al azar").assertDoesNotExist()
    }

    /** Con todas las ilustraciones magenta, solo queda a plena luz la de quien ha salido. */
    @Test fun seIluminaElPanelDelRival() {
        val vm = app.mesa(partida(4).conCartas(0, 1, 2, 3))
        for (i in 1..4) app.waitUntil(5000) {
            app.onAllNodes(hasContentDescription("Ilustración de Artista $i")).fetchSemanticsNodes().isNotEmpty()
        }
        abrir()
        app.tocarEn(texto("Rival al azar"))
        app.waitForIdle()
        val foto = app.onNodeWithTag("lienzo").captureToImage().asAndroidBitmap()
        val rojo = listOf(1270 to 440, 10 to 440, 10 to 355, 1270 to 355)
            .map { (x, y) -> Color.red(foto.getPixel(x * foto.width / 1280, y * foto.height / 800)) }
        val rival = vm.tiradas.single().resultado
        assertTrue("$rojo, ha salido $rival", rojo[rival] > 240)
        assertTrue("$rojo, ha salido $rival", rojo.filterIndexed { i, _ -> i != rival }.all { it < 120 })
    }

    @Test fun losBotonesNoSePisanNiSeSalen() {
        val vm = app.mesa(partida(2))
        fun comprobar(rival: Boolean) {
            abrir()
            app.waitForIdle()
            val botones = (listOfNotNull("Cerrar", "Moneda", "Rival al azar".takeIf { rival }).map { texto(it) } +
                listOf(4, 6, 8, 10, 12, 20).map { app.onNodeWithContentDescription(dado(it)) } +
                app.onNodeWithContentDescription(VACIO)).map { caja(it.fetchSemanticsNode().boundsInRoot) }
            botones.forEachIndexed { i, a ->
                assertTrue("$a", a.left >= 0 && a.top >= 0 && a.right <= 1280 && a.bottom <= 800)
                assertTrue("Se acierta con el dedo: $a", a.width > 39.5f && a.height > 39.5f)
                for (b in botones.drop(i + 1)) assertFalse("$a y $b", a.overlaps(b))
            }
            app.tocarEn(texto("Cerrar"))
        }
        comprobar(rival = false)
        app.tocarEn("Girar la mesa")
        comprobar(rival = false)
        app.tocarEn(texto("Nueva partida"))
        app.tocarEn("6 jugadores")
        app.tocarEn(texto("Empezar con 6 jugadores"))
        assertEquals(6, vm.ui.value.partida!!.config.jugadores.size)
        comprobar(rival = true)
    }

    private fun entero(texto: String) = app.onAllNodesWithText(texto, useUnmergedTree = true).apply {
        fetchSemanticsNodes().indices.forEach {
            val medidas = mutableListOf<TextLayoutResult>()
            get(it).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(medidas)
            val m = medidas.single()
            val ultima = m.lineCount - 1
            assertFalse("«$texto» no cabe", m.isLineEllipsized(ultima) || m.getLineRight(ultima) > m.size.width + 1)
        }
    }

    @Test fun unNombreLargoCabeEnElResultado() {
        val nombres = listOf("Quien Empieza", "Maximiliano Jose", "Guadalupe Marina")
        val vm = app.mesa(partida(3, nombres = nombres))
        abrir()
        app.tocarEn(texto("Rival al azar"))
        app.waitForIdle()
        entero(nombres[vm.tiradas.single().resultado]).assertCountEquals(3) // En su panel y hacia los dos lados.
    }

    /** El resultado va dentro de un círculo: lo que llegue a su borde se corta. */
    @Test fun elResultadoNoTocaElBordeDelCirculo() {
        val vm = app.mesa(partida(2))
        abrir()
        fun dentro(texto: String) {
            val centro = caja(app.onNode(hasContentDescription("$texto. Lanzar otra vez")).fetchSemanticsNode().boundsInRoot).center
            for (nodo in app.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes()) {
                val letras = caja(nodo.boundsInRoot)
                // La mesa está en vertical: lo ancho de la letra va de arriba abajo. De alto ocupa menos que su línea.
                val alto = letras.width * 0.32f
                for (x in listOf(letras.center.x - alto, letras.center.x + alto)) for (y in listOf(letras.top, letras.bottom)) {
                    val lejos = (Offset(x, y) - centro).getDistance()
                    assertTrue("$texto llega a $lejos y el círculo a 88", lejos < 87)
                }
            }
        }
        val vistas = mutableSetOf<Int>()
        while (vistas.size < 2) {
            app.tocarEn(texto("Moneda"))
            app.waitForIdle()
            dentro(moneda(vm.tiradas.last()))
            vistas += vm.tiradas.last().resultado
        }
        do {
            app.tocarEn(dado(20))
            app.waitForIdle()
            dentro("${vm.tiradas.last().resultado}")
        } while (vm.tiradas.last().resultado < 10)
    }

    /** El botón nuevo quita sitio a los textos de la barra. */
    @Test fun losTextosDeLaBarraDeSiempreCaben() {
        app.mesa(partida(4, LIBRE, listOf("", "Guadalupe Marina")).ajustar(1, RADIACION, 13, 0).pasarTurno(1))
        entero("${LIBRE.titulo}, ronda 1").assertCountEquals(1)
        entero("Turno de Guadalupe Marina").assertCountEquals(1)
        entero("Muele 13 por radiación").assertCountEquals(1)
        app.tocarEn("Preguntar al árbitro")
        entero("El árbitro llegará en la próxima versión").assertCountEquals(1)
    }
}
