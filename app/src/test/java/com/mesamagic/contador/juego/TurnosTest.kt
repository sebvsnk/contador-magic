package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VENENO
import com.mesamagic.contador.juego.Contador.VIDA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnosTest {
    private fun Partida.vez(veces: Int) = (1..veces).fold(this) { p, _ -> p.pasarTurno(0) }
    private fun Partida.tr() = estado().run { turno to ronda }

    @Test fun laRondaSubeAlVolverAQuienEmpezo() {
        val p = mesa(empieza = 2)
        assertEquals(listOf(2 to 1, 3 to 1, 0 to 1, 1 to 1, 2 to 2), (0..4).map { p.vez(it).tr() })
    }

    @Test fun laRondaSubeAunqueQuienEmpezoEsteEliminado() {
        val p = mesa(3).ajustar(0, VIDA, -40, 0)
        assertEquals(listOf(1 to 1, 2 to 1, 1 to 2), (1..3).map { p.vez(it).tr() })
    }

    @Test fun causas() {
        fun causa(p: Partida) = p.estado().jugadores[0].causa
        assertEquals(Causa.SIN_VIDAS, causa(mesa().ajustar(0, VIDA, -40, 0)))
        assertNull(causa(mesa().ajustar(0, VENENO, 9, 0)))
        assertEquals(Causa.VENENO, causa(mesa().ajustar(0, VENENO, 10, 0)))
        assertNull(causa(mesa().ajustar(0, COMANDANTE, 11, 0, 1).ajustar(0, COMANDANTE, 10, 0, 2)))
        assertEquals(Causa.COMANDANTE, causa(mesa().ajustar(0, COMANDANTE, 21, 0, 1)))
    }

    @Test fun sigueEnJuegoYVuelveAContar() {
        val p = mesa().ajustar(0, VIDA, -40, 0).marcar(0, Marca.SIGUE, 1)
        assertNull(p.estado().jugadores[0].causa)
        assertEquals(Causa.SIN_VIDAS, p.marcar(0, null, 2).estado().jugadores[0].causa)
    }

    @Test fun saleDeLaPartida() =
        assertEquals(Causa.SALE, mesa().marcar(0, Marca.SALE, 0).estado().jugadores[0].causa)

    @Test fun ganaElUltimo() {
        val e = mesa(2).ajustar(0, VIDA, -40, 0).estado()
        assertTrue(e.terminada)
        assertEquals(1, e.ganador)
    }

    @Test fun siCaenTodosNoGanaNadieYNoHayMasTurnos() {
        val p = mesa(2).ajustar(0, VIDA, -40, 0).ajustar(1, VIDA, -40, 0)
        assertTrue(p.estado().terminada)
        assertNull(p.estado().ganador)
        assertEquals(p, p.pasarTurno(9))
    }

    @Test fun radiacionAvisaUnaVezPorTurno() {
        val p = mesa().ajustar(1, RADIACION, 3, 0).pasarTurno(1)
        assertEquals(3, p.estado().muele)
        val q = p.moler(2, 2)
        val j = q.estado().jugadores[1]
        assertEquals(p.cambios.size + 1, q.cambios.size)
        assertEquals(listOf(38, 1, 0), listOf(j.vida, j.radiacion, q.estado().muele))
        assertEquals(0, p.moler(0, 2).estado().muele)
        assertEquals(3, q.deshacer(3).estado().muele)
    }

    @Test fun laRadiacionGanadaEnElPropioTurnoNoAvisa() =
        assertEquals(0, mesa().ajustar(0, RADIACION, 2, 0).estado().muele)

    @Test fun noSeMuelenMasDeLasQueHay() {
        assertThrows(IllegalArgumentException::class.java) {
            mesa().ajustar(1, RADIACION, 1, 0).pasarTurno(1).moler(2, 2)
        }
    }
}
