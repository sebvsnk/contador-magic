package com.mesamagic.contador.mesa

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.mesamagic.contador.Inicio
import com.mesamagic.contador.dibujo.RELEVO_MS
import com.mesamagic.contador.dibujo.TURNO_MS
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.ajustar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

/** La escena que se ve al abrir la app. */
class PortadaTest {
    @get:Rule val app = createComposeRule()

    private fun texto(texto: String) = app.onNodeWithText(texto)
    private fun pulsar(texto: String) = texto(texto).performTouchInput { click() }
    private fun foto() = app.onNodeWithTag("rosetones").captureToImage().asAndroidBitmap()

    @Test fun empezarEstaEnElCentroYLlevaANuevaPartida() {
        app.portada(null)
        texto("Seguir la partida").assertDoesNotExist()
        texto("Nueva partida").assertDoesNotExist()
        val lienzo = app.onNodeWithTag("lienzo").fetchSemanticsNode().boundsInRoot.center
        val boton = texto("Empezar").fetchSemanticsNode().boundsInRoot.center
        assertEquals(lienzo.x, boton.x, 2f)
        assertEquals(lienzo.y, boton.y, 2f)
        app.onNodeWithText("Empezar", useUnmergedTree = true).fetchSemanticsNode().seLeeEntero()
        pulsar("Empezar")
        texto("Nueva partida").assertIsDisplayed()
        texto("Empezar").assertDoesNotExist()
        app.onNodeWithTag("rosetones").assertDoesNotExist()
        pulsar("Empezar con 4 jugadores")
        app.seVeLaMesa()
    }

    @Test fun conUnaAMediasSePuedeSeguir() {
        app.portada(partida(4).ajustar(0, VIDA, -7, 0))
        app.onNodeWithTag("vida1").assertDoesNotExist()
        pulsar("Seguir la partida")
        app.seVeLaMesa()
        app.vidas(1, "33")
    }

    /** «Empezar» no tira la que hay: se puede volver a ella. */
    @Test fun empezarNoPierdeLaQueHay() {
        app.portada(partida(4).ajustar(0, VIDA, -7, 0))
        pulsar("Empezar")
        texto("Nueva partida").assertIsDisplayed()
        pulsar("Volver")
        app.vidas(1, "33")
    }

    @Test fun unaTerminadaNoSeSigue() {
        app.portada(partida(2).cae(1))
        texto("Seguir la partida").assertDoesNotExist()
        texto("Empezar").assertIsDisplayed()
    }

    /** Android cierra las apps de fondo cuando le falta memoria: al volver a media partida, sale la mesa y no la portada. */
    @Test fun siAndroidLaCierraVuelveALaMesa() {
        val (vm, arbitro) = montar(partida(4).ajustar(0, VIDA, -7, 0))
        val memoria = StateRestorationTester(app)
        memoria.setContent { Inicio(vm, arbitro) }
        pulsar("Seguir la partida")
        app.seVeLaMesa()
        memoria.emulateSavedInstanceStateRestore()
        app.seVeLaMesa()
        texto("Empezar").assertDoesNotExist()
    }

    /**
     * Montar la mesa cuesta un rato en el que no se dibuja nada: si empezara al tocar, la portada se quedaría congelada y
     * parecería que el toque no ha llegado. Solo cuenta el primero.
     */
    @Test fun primeroRespondeYDespuesMontaLoQueHayDetras() {
        app.portada(partida(4))
        app.waitForIdle()
        app.mainClock.autoAdvance = false
        val antes = app.onNodeWithTag("lienzo").captureToImage().asAndroidBitmap()
        pulsar("Seguir la partida")
        app.mainClock.advanceTimeBy(200)
        app.onNodeWithTag("vida1").assertDoesNotExist()
        assertFalse("No reacciona", antes.sameAs(app.onNodeWithTag("lienzo").captureToImage().asAndroidBitmap()))
        pulsar("Empezar")
        app.mainClock.advanceTimeBy(1000)
        app.vidas(1, "40")
        texto("Nueva partida").assertDoesNotExist()
    }

    /** Con el reloj parado, para mirar momentos concretos. Las vidrieras se cargan aparte y hay que esperarlas. */
    @Test fun laVidrieraSeMueveYDaPasoAOtra() {
        app.mainClock.autoAdvance = false
        app.portada(null)
        fun en(ms: Int) = app.mainClock.advanceTimeBy(ms.toLong()).let {
            repeat(20) { Thread.sleep(50); app.mainClock.advanceTimeByFrame() }
            foto()
        }
        val fotos = listOf(en(RELEVO_MS), en(2000), en(TURNO_MS))
        for ((a, b) in fotos.zipWithNext()) assertFalse("No se mueve", a.sameAs(b))
        // El botón está siempre a mano.
        texto("Empezar").assertIsDisplayed()
    }
}
