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

class CausasTest {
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

    @Test fun siCaenTodosNoGanaNadie() {
        val p = mesa(2).ajustar(0, VIDA, -40, 0).ajustar(1, VIDA, -40, 0)
        assertTrue(p.estado().terminada)
        assertNull(p.estado().ganador)
    }

    @Test fun cadaUnoMueleSuRadiacion() {
        val p = mesa().ajustar(1, RADIACION, 3, 0).ajustar(2, RADIACION, 5, 0)
        val q = p.moler(1, 2, 2)
        assertEquals("Es un solo cambio", p.cambios.size + 1, q.cambios.size)
        assertEquals(listOf(38 to 1, 40 to 5), q.estado().jugadores.slice(1..2).map { it.vida to it.radiacion })
        assertEquals(p.estado(), q.deshacer(3).estado())
        assertEquals("Si todas eran tierras no cambia nada", p, p.moler(1, 0, 2))
    }

    @Test fun noSeMuelenMasDeLasQueHay() {
        assertThrows(IllegalArgumentException::class.java) {
            mesa().ajustar(1, RADIACION, 1, 0).ajustar(2, RADIACION, 9, 0).moler(1, 2, 2)
        }
    }
}
