package com.mesamagic.contador.mesa

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.mesamagic.contador.ANCHO
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.juego.Contador.ENERGIA
import com.mesamagic.contador.juego.Contador.MANA
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.LIBRE
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.Tirada
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.cambiarMomento
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.extras
import com.mesamagic.contador.juego.pasarTurno
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** La mesa de tres a seis con todos mirando hacia abajo. Las posiciones van en unidades de la maqueta: 1280 × 800. */
class AbajoTest {
    @get:Rule val app = createComposeRule()

    private val MesaViewModel.tiradas get() = ui.value.partida!!.cambios.filterIsInstance<Tirada>()

    private fun enUnidades(r: Rect): Rect = app.onNodeWithTag("lienzo").fetchSemanticsNode().boundsInRoot.let { l ->
        val u = ANCHO / l.width
        Rect((r.left - l.left) * u, (r.top - l.top) * u, (r.right - l.left) * u, (r.bottom - l.top) * u)
    }

    private fun que(descripcion: String) = enUnidades(app.onNodeWithContentDescription(descripcion).fetchSemanticsNode().boundsInRoot)

    /** En un panel del derecho se resta a la izquierda; en uno girado, visto desde la tablet, a la derecha. */
    @Test fun alGirarLosDeArribaMiranHaciaAbajo() {
        val vm = app.mesa(partida(4))
        app.toque(560, 150)
        app.vidas(3, "39")
        app.girarLaMesa()
        app.waitForIdle()
        assertTrue(vm.ui.value.haciaAbajo)
        app.toque(560, 200)
        app.toque(560, 200)
        app.vidas(3, "41")
        app.toque(720, 200)
        app.vidas(4, "39")
        app.toque(1200, 500)
        app.vidas(1, "41")
        app.toque(80, 500)
        app.vidas(2, "39")
        app.girarLaMesa()
        app.toque(560, 150)
        app.vidas(3, "40")
    }

    /** Al derecho, el − queda siempre a la izquierda del +. */
    @Test fun nadieEstaDelReves() {
        app.mesa(partida(6))
        app.girarLaMesa()
        app.waitForIdle()
        fun x(tag: String) = app.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.x
        for (i in 1..6) assertTrue("Jugador $i", x("menos$i") < x("mas$i"))
    }

    @Test fun losBotonesDeLaIslaCabenEnLasDosVistas() {
        app.mesa(partida(4, LIBRE).ajustar(1, RADIACION, 13, 0).cambiarMomento(1).pasarTurno(2))
        for (vuelta in 1..2) {
            app.waitForIdle()
            app.onNodeWithText("Pasar turno").fetchSemanticsNode().seLeeEntero()
            val botones = listOf(
                "Ronda 1. Turno de Jugador 2", "Deshacer", "Historial", "Girar la mesa", "Es de día. Pasar a la noche", "Moneda y dados",
                "Más opciones de la mesa", "Preguntar al árbitro",
            ).map(::que) + enUnidades(app.onNodeWithText("Pasar turno").fetchSemanticsNode().boundsInRoot)
            botones.forEachIndexed { i, a ->
                assertTrue("$a", a.left >= 0 && a.top >= 0 && a.right <= 1280 && a.bottom <= 800)
                for (b in botones.drop(i + 1)) assertFalse("$a y $b", a.deflate(0.5f).overlaps(b.deflate(0.5f)))
            }
            app.girarLaMesa()
        }
    }

    @Test fun elRivalQueSaleSeEscribeUnaSolaVez() {
        val vm = app.mesa(partida(4))
        app.girarLaMesa()
        app.tocarEn("Moneda y dados")
        app.tocarEn(app.onNodeWithText("Rival al azar"))
        app.waitForIdle()
        val rival = "Jugador ${vm.tiradas.single().resultado + 1}"
        app.onNodeWithContentDescription("$rival. Lanzar otra vez").assertIsDisplayed()
        // En su panel y en el resultado, sin la copia para quien estaría enfrente.
        app.onAllNodesWithText(rival, useUnmergedTree = true).assertCountEquals(2)
    }

    private fun Partida.conCinta(jugador: Int) =
        config.formato.extras.fold(this) { p, c -> if (c == MANA) p else p.ajustar(jugador, c, 2, 0) }

    /** Con seis, el dado se para encima del panel del centro: las vidas bajan y los contadores de la cinta esperan. */
    @Test fun elDadoNoTapaLasVidasDeNadie() {
        app.mesa(partida(6).conCinta(4))
        app.girarLaMesa()
        app.waitForIdle()
        val alPrincipio = app.onAllNodesWithTag("vida5", useUnmergedTree = true).fetchSemanticsNodes().size
        assertEquals(1, alPrincipio)
        app.onNodeWithContentDescription("Pistas de Jugador 5: 2").assertIsDisplayed()
        app.tocarEn("Moneda y dados")
        app.tocarEn("Lanzar un dado de 20")
        app.waitForIdle()
        val letrero = app.onAllNodesWithTag("letrero").fetchSemanticsNodes().single().boundsInRoot
        for (i in 1..6) {
            val vidas = app.tinta("vida$i")
            assertFalse("$letrero y las vidas de $i, $vidas", letrero.overlaps(vidas))
            for (signo in listOf("menos$i", "mas$i")) {
                assertFalse(signo, vidas.overlaps(app.onNodeWithTag(signo, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot))
            }
        }
        app.onNodeWithContentDescription("Pistas de Jugador 5: 2").assertDoesNotExist()
        app.tocarEn(app.onNodeWithText("Cerrar"))
        app.onNodeWithContentDescription("Pistas de Jugador 5: 2").assertIsDisplayed()
    }

    @Test fun loAbiertoYLoContadoSiguenAlGirar() {
        val vm = app.mesa(partida(5).ajustar(3, VIDA, -7, 0))
        app.elegir("Energía", "Jugador 4")
        app.girarLaMesa()
        app.tocarEn("Añadir uno")
        app.tocarEn(app.onNodeWithText("Listo"))
        app.vidas(4, "33")
        assertEquals(2, vm.ui.value.partida!!.estado().jugadores[3].valor(ENERGIA))
    }
}
