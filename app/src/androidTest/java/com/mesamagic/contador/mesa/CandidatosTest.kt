package com.mesamagic.contador.mesa

import android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.mesamagic.contador.cartas.Respuesta
import com.mesamagic.contador.cartas.arte
import com.mesamagic.contador.cartas.carta
import com.mesamagic.contador.cartas.pagina
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CountDownLatch

private const val SIN_CONEXION = "No hay conexión con Scryfall. Puedes empezar igualmente, sin ilustración."

class CandidatosTest {
    @get:Rule val app = createAndroidComposeRule<ComponentActivity>()
    private val red = redDePrueba()

    @Before fun comoLaAppDeVerdad() {
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("settings put secure show_ime_with_hard_keyboard 1").close()
        app.runOnUiThread {
            WindowCompat.setDecorFitsSystemWindows(app.activity.window, false)
            app.activity.window.setSoftInputMode(SOFT_INPUT_ADJUST_NOTHING)
        }
    }

    private fun campo(jugador: Int) = app.onNodeWithContentDescription("Comandante de Jugador $jugador")
    private fun esperar(descripcion: String) = app.waitUntil("No sale «$descripcion»", 5000) {
        app.onAllNodes(hasContentDescription(descripcion)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun seEligeTocandoLaCarta() {
        val vm = app.mesa(null, red)
        campo(1).performTextInput("ondra")
        esperar("Elegir Ondra, Last Light")
        app.onNodeWithText("Comandante de Jugador 1").assertIsDisplayed()
        app.onNodeWithText("Artista 2").assertIsDisplayed()
        app.pulsar("Elegir Ondra, Last Light")
        campo(1).assertTextEquals("Ondra, Last Light")
        app.onNodeWithTag("candidatos").assertDoesNotExist()
        app.onNodeWithText("Empezar con 4 jugadores").performTouchInput { click() }
        app.tocarEn("Sumar 1 vida a Jugador 2") // Hasta el primer cambio, a quien empieza se le lee eso, y no su comandante.
        app.onNodeWithText("Ondra, Last Light").assertIsDisplayed()
        assertEquals(arte(2), vm.ui.value.partida!!.config.jugadores[0].arte)
    }

    @Test fun seguirEscribiendoQuitaLaCartaSinPerderLetras() {
        val vm = app.mesa(null, red)
        campo(1).performTextInput("ondra")
        esperar("Elegir Ondra, Last Light")
        app.pulsar("Elegir Ondra, Last Light")
        campo(1).performTextInput("e")
        campo(1).performTextInput("r")
        campo(1).assertTextEquals("Ondra, Last Lighter")
        app.waitForIdle()
        assertNull(vm.ui.value.borrador.jugadores[0].arte)
    }

    @Test fun sinIlustracionCierraLaListaYVuelveAlTocarElCampo() {
        app.mesa(null, red)
        campo(2).performTextInput("ondra")
        esperar("Elegir Ondra, Tide Caller")
        app.onNodeWithText("Sin ilustración").performTouchInput { click() }
        app.onNodeWithTag("candidatos").assertDoesNotExist()
        campo(2).assertTextEquals("ondra")
        campo(2).performTouchInput { click() }
        esperar("Elegir Ondra, Tide Caller")
        app.onNodeWithContentDescription("Nombre de Jugador 3").performTouchInput { click() }
        app.onNodeWithTag("candidatos").assertDoesNotExist()
    }

    @Test fun conOtrasCartasLaListaVuelveArriba() {
        red.responder = { url ->
            val serie = if ("ondra+t" in url) "Tide" else "Light"
            if ("/cards/search" in url) pagina(*Array(20) { carta(it, "Ondra $serie $it") }) else Respuesta(404)
        }
        app.mesa(null, red)
        campo(1).performTextInput("ondra")
        esperar("Elegir Ondra Light 0")
        app.onNode(hasScrollToIndexAction()).performScrollToIndex(19)
        app.onNodeWithContentDescription("Elegir Ondra Light 0").assertDoesNotExist()
        campo(1).performTextInput(" t")
        esperar("Elegir Ondra Tide 0")
        app.onNodeWithContentDescription("Elegir Ondra Tide 0").assertIsDisplayed()
    }

    @Test fun sinConexionSePuedeEmpezar() {
        red.cortada = true
        app.mesa(null, red)
        campo(1).performTextInput("ondra")
        app.waitUntil(5000) { app.onAllNodes(hasText(SIN_CONEXION)).fetchSemanticsNodes().isNotEmpty() }
        app.onNodeWithText("Empezar con 4 jugadores").performTouchInput { click() }
        app.tocarEn("Sumar 1 vida a Jugador 2") // Hasta el primer cambio, a quien empieza se le lee eso, y no su comandante.
        app.onNodeWithText("ondra").assertIsDisplayed()
        app.pulsar("Restar 1 vida a Jugador 1")
        app.vidas(1, "39")
    }

    @Test fun conLaRedColgadaSePuedeEmpezar() {
        val cuelga = CountDownLatch(1)
        red.responder = { cuelga.await(); Respuesta(404) }
        try {
            app.mesa(null, red)
            campo(1).performTextInput("ondra")
            app.waitUntil(5000) { red.pedidas.isNotEmpty() }
            app.onNodeWithText("Buscando…").assertIsDisplayed()
            app.onNodeWithText("Empezar con 4 jugadores").performTouchInput { click() }
            app.pulsar("Restar 1 vida a Jugador 1")
            app.vidas(1, "39")
        } finally {
            cuelga.countDown()
        }
    }

    @Test fun siNoHayNingunoSeDice() {
        red.responder = { Respuesta(404) }
        app.mesa(null, red)
        campo(1).performTextInput("ondra")
        val aviso = "No hay ningún comandante con ese nombre. Prueba con menos letras o en inglés."
        app.waitUntil(5000) { app.onAllNodes(hasText(aviso)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun quitadasNoSeBuscaNada() {
        app.mesa(null, red)
        app.pulsar("Sin ilustraciones")
        campo(1).performTextInput("ondra")
        Thread.sleep(800)
        app.onNodeWithTag("candidatos").assertDoesNotExist()
        assertEquals(emptyList<String>(), red.pedidas)
    }

    @Test fun elAjusteSoloSaleSiHayComandante() {
        app.mesa(null, red)
        app.onNodeWithContentDescription("Con ilustraciones").assertIsDisplayed()
        app.onNodeWithText("Modern").performTouchInput { click() }
        app.onNodeWithContentDescription("Con ilustraciones").assertDoesNotExist()
    }

    @Test fun losJugadosHacePocoSeEligenSinEscribir() {
        val vm = app.mesa(partida(2).conCartas(0, 1), red)
        app.irANuevaPartida()
        campo(1).assertTextEquals("Carta 1")
        campo(1).performTouchInput { click() }
        app.onNodeWithText("Jugados hace poco. La estrella guarda el mazo.").assertIsDisplayed()
        app.onNodeWithText("Artista 2").assertIsDisplayed()
        app.pulsar("Elegir Carta 2")
        campo(1).assertTextEquals("Carta 2")
        app.onNodeWithTag("candidatos").assertDoesNotExist()
        assertEquals(arte(2), vm.ui.value.borrador.jugadores[0].arte)
        campo(1).performTouchInput { click() }
        app.onNodeWithText("Cerrar").performTouchInput { click() }
        app.onNodeWithTag("candidatos").assertDoesNotExist()
        campo(1).assertTextEquals("Carta 2")
    }

    @Test fun laXBorraElNombre() {
        val vm = app.mesa(null, red)
        app.onNodeWithContentDescription("Borrar el comandante de Jugador 1").assertDoesNotExist()
        campo(1).performTextInput("ondra")
        esperar("Elegir Ondra, Last Light")
        app.pulsar("Elegir Ondra, Last Light")
        app.pulsar("Borrar el comandante de Jugador 1")
        campo(1).assertTextEquals("Comandante", "")
        app.waitForIdle()
        assertEquals("" to null, vm.ui.value.borrador.jugadores[0].run { comandante to arte })
        app.onNodeWithTag("candidatos").assertDoesNotExist()
        app.onNodeWithContentDescription("Borrar el comandante de Jugador 1").assertDoesNotExist()
        campo(1).performTextInput("ondra")
        esperar("Elegir Ondra, Tide Caller")
        app.pulsar("Borrar el comandante de Jugador 1")
        campo(1).performTextInput("on")
        campo(1).assertTextEquals("on")
    }

    @Test fun losMazosSeGuardanConLaEstrellaYSeAsignanDeUnToque() {
        val vm = app.mesa(partida(2).conCartas(0, 1), red)
        fun arriba(que: String) = app.onNodeWithContentDescription(que).fetchSemanticsNode().boundsInRoot.top
        app.irANuevaPartida()
        campo(1).performTouchInput { click() }
        app.onNodeWithText("Mazos guardados").assertDoesNotExist()
        val antes = arriba("Elegir Carta 2")
        app.pulsar("Guardar Carta 2 en los mazos")
        app.onNodeWithContentDescription("Quitar Carta 2 de los mazos").assertIsDisplayed()
        assertEquals("No se mueve de debajo del dedo", antes, arriba("Elegir Carta 2"))
        assertEquals(listOf("Carta 2"), vm.ui.value.mazos.map { it.comandante })
        app.onNodeWithText("Cerrar").performTouchInput { click() }
        campo(2).performTouchInput { click() }
        app.onNodeWithText("Mazos guardados").assertIsDisplayed()
        assertTrue(arriba("Elegir Carta 2") < arriba("Elegir Carta 1"))
        app.pulsar("Elegir Carta 2")
        campo(2).assertTextEquals("Carta 2")
        assertEquals(arte(2), vm.ui.value.borrador.jugadores[1].arte)
        campo(2).performTouchInput { click() }
        app.pulsar("Quitar Carta 2 de los mazos")
        app.onNodeWithContentDescription("Elegir Carta 2").assertIsDisplayed()
        assertEquals(emptyList<Any>(), vm.ui.value.mazos)
    }

    /** Se pueden preparar todos seguidos, sin haber jugado con ellos. */
    @Test fun losMazosSeGuardanTambienDesdeLaBusqueda() {
        val vm = app.mesa(null, red)
        campo(1).performTextInput("ondra")
        esperar("Elegir Ondra, Last Light")
        app.pulsar("Guardar Ondra the Third en los mazos")
        app.pulsar("Guardar Ondra, Last Light en los mazos")
        app.onNodeWithContentDescription("Quitar Ondra, Last Light de los mazos").assertIsDisplayed()
        app.pulsar("Borrar el comandante de Jugador 1")
        app.onNodeWithText("Mazos guardados").assertIsDisplayed()
        app.pulsar("Elegir Ondra the Third")
        campo(1).assertTextEquals("Ondra the Third")
        assertEquals(arte(3), vm.ui.value.borrador.jugadores[0].arte)
    }

    /** Los que se escribieron sin elegir carta también valen, y después se puede seguir escribiendo. */
    @Test fun unoSinIlustracionTambienSeEligeYSePuedeCambiar() {
        val vm = app.mesa(null, red)
        app.pulsar("Sin ilustraciones")
        campo(1).performTextInput("Atraxa")
        app.onNodeWithText("Empezar con 4 jugadores").performTouchInput { click() }
        app.irANuevaPartida()
        campo(2).performTouchInput { click() }
        app.pulsar("Elegir Atraxa")
        campo(2).assertTextEquals("Atraxa")
        campo(2).performTextInput("s")
        campo(2).performTextInput("x")
        campo(2).assertTextEquals("Atraxasx")
        app.waitForIdle()
        assertEquals("Atraxasx", vm.ui.value.borrador.jugadores[1].comandante)
        assertEquals(emptyList<String>(), red.pedidas)
    }

    private fun teclado() =
        ViewCompat.getRootWindowInsets(app.activity.window.decorView)!!.getInsets(WindowInsetsCompat.Type.ime()).bottom

    @Test fun conElTecladoAbiertoSeVenSeisRecientes() {
        val seis = partida(6).conCartas(0, 1, 2, 3, 4, 5)
        app.mesa(seis, red)
        app.irANuevaPartida()
        campo(2).performTouchInput { click() }
        app.waitUntil("No sale el teclado", 8000) { teclado() > 200 }
        for (i in 1..6) {
            val r = app.onNodeWithContentDescription("Elegir Carta $i").fetchSemanticsNode().boundsInRoot
            val libre = app.activity.window.decorView.height - teclado()
            assertTrue("La $i acaba en $r y el teclado empieza en $libre", r.bottom <= libre && r.height > 140)
        }
    }

    @Test fun conElTecladoAbiertoSeVenTresCandidatos() {
        app.mesa(null, red)
        campo(2).performTouchInput { click() }
        app.waitUntil("No sale el teclado", 8000) { teclado() > 200 }
        campo(2).performTextInput("ondra")
        esperar("Elegir Ondra the Third")
        val pie = { app.onNodeWithContentDescription("Elegir Ondra the Third").fetchSemanticsNode().boundsInRoot }
        val libre = { app.activity.window.decorView.height - teclado() }
        assertTrue("Acaba en ${pie()} y el teclado empieza en ${libre()}", pie().bottom <= libre() && pie().height > 140)
    }
}
