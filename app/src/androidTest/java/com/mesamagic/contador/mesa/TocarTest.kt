package com.mesamagic.contador.mesa

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TocarTest {
    @get:Rule val app = createComposeRule()

    @Test fun tocarSumaYResta() {
        app.mesa(partida())
        app.pulsar("Sumar 1 vida a Jugador 1")
        app.vidas(1, "41")
        app.pulsar("Restar 1 vida a Jugador 1")
        app.vidas(1, "40")
    }

    @Test fun mantenerSumaDiezUnaSolaVez() {
        app.mesa(partida())
        val restar = app.onNodeWithContentDescription("Restar 1 vida a Jugador 2")
        restar.performTouchInput { down(center); advanceEventTime(600); up() }
        app.vidas(2, "30")
        restar.performTouchInput { down(center); advanceEventTime(500); up() }
        app.vidas(2, "29")
    }

    @Test fun elBordeInclinadoCuentaParaElPanelQueSeVe() {
        app.mesa(partida())
        app.toque(820, 632)
        app.vidas(2, "41")
        app.vidas(1, "40")
        app.toque(840, 632)
        app.vidas(2, "41")
        app.vidas(1, "39")
    }

    @Test fun losDeArribaCuentanDesdeSuSitio() {
        app.mesa(partida())
        app.toque(120, 180)
        app.vidas(4, "41")
    }

    @Test fun dosDedosEnDosPanelesALaVez() {
        app.mesa(partida())
        app.enMesa {
            down(0, punto(120, 180))
            down(1, punto(1150, 600))
            up(0)
            up(1)
        }
        app.vidas(4, "41")
        app.vidas(1, "41")
    }

    @Test fun dosDedosEnLaMismaMitadCuentanLosDos() {
        app.mesa(partida())
        app.enMesa {
            down(0, punto(1150, 600))
            down(1, punto(1180, 560))
            up(0)
            up(1)
        }
        app.vidas(1, "42")
    }

    @Test fun arrastrarFueraNoCuenta() {
        app.mesa(partida())
        app.enMesa {
            down(punto(1150, 600))
            moveTo(punto(640, 100))
            up()
        }
        app.vidas(1, "40")
        app.vidas(5, "40")
    }

    @Test fun laIslaPasaElTurnoYDeshace() {
        app.mesa(partida(2))
        fun ver(que: String) = app.onNodeWithContentDescription(que).assertIsDisplayed()
        ver("Ronda 1. Turno de Jugador 1")
        app.tocarEn(app.onNodeWithText("Pasar turno"))
        ver("Ronda 1. Turno de Jugador 2")
        app.onNodeWithText("Su turno").assertIsDisplayed()
        app.tocarEn(app.onNodeWithText("Pasar turno"))
        ver("Ronda 2. Turno de Jugador 1")
        app.tocarEn("Deshacer")
        ver("Ronda 1. Turno de Jugador 2")
        app.tocarEn("Preguntar al árbitro")
        app.onNodeWithText("El árbitro llegará en la próxima versión").assertIsDisplayed()
    }

    /** La isla flota sobre los paneles: fallar un botón por poco no debe cambiarle las vidas a nadie. */
    @Test fun losToquesEntreLosBotonesDeLaIslaNoCambianNada() {
        val vm = app.mesa(partida(4))
        app.waitForIdle()
        val antes = vm.ui.value.partida
        for ((x, y) in listOf(345 to 390, 382 to 410, 483 to 380, 483 to 421, 600 to 400, 744 to 374, 893 to 426, 640 to 352)) app.toque(x, y)
        app.waitForIdle()
        assertEquals(antes, vm.ui.value.partida)
    }

    @Test fun losToquesEnLasPlacasNoCambianLasVidas() {
        val vm = app.mesa(partida(4))
        app.waitForIdle()
        val antes = vm.ui.value.partida
        // El nombre, el muelle entre los contadores y el menú, y el hueco entre las dos placas.
        for ((x, y) in listOf(950 to 690, 1130 to 755, 950 to 716)) app.toque(x, y)
        app.waitForIdle()
        assertEquals(antes, vm.ui.value.partida)
    }
}
