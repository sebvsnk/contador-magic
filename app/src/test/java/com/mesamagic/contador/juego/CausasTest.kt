package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VENENO
import com.mesamagic.contador.juego.Contador.VIDA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CausasTest {
    private fun Partida.uno() = estado().jugadores[0].run { causa to duda }

    /** Nadie cae solo: la app pregunta, y hasta que se conteste sigue en juego. */
    @Test fun antesDeEliminarSePregunta() {
        fun casos(p: Partida) = listOf(p.uno(), p.marcar(0, Marca.PIERDE, 1).uno(), p.marcar(0, Marca.SIGUE, 1).uno())
        fun tras(causa: Causa) = listOf(null to true, causa to false, null to false)
        assertEquals(tras(Causa.SIN_VIDAS), casos(mesa().ajustar(0, VIDA, -40, 0)))
        assertEquals("Por debajo de cero, igual", tras(Causa.SIN_VIDAS), casos(mesa().ajustar(0, VIDA, -45, 0)))
        assertEquals(tras(Causa.VENENO), casos(mesa().ajustar(0, VENENO, 10, 0)))
        assertEquals(tras(Causa.COMANDANTE), casos(mesa().ajustar(0, COMANDANTE, 21, 0, 1)))
        for (p in listOf(
            mesa(), mesa().ajustar(0, VIDA, -39, 0), mesa().ajustar(0, VENENO, 9, 0),
            mesa().ajustar(0, COMANDANTE, 11, 0, 1).ajustar(0, COMANDANTE, 10, 0, 2),
        )) assertEquals(null to false, p.uno())
    }

    @Test fun mientrasSePreguntaSigueEnJuego() {
        val p = mesa(2).tomar(0, Titulo.MONARCA, 0).ajustar(0, VIDA, -40, 1)
        assertFalse(p.estado().terminada)
        assertNull(p.estado().ganador)
        assertEquals(listOf(0), p.estado().rivales(1))
        assertEquals(0, p.estado().titulos[Titulo.MONARCA])
        p.marcar(0, Marca.PIERDE, 2).estado().run {
            assertEquals(1, ganador)
            assertNull(titulos[Titulo.MONARCA])
        }
    }

    /** Si caen los dos a la vez, no gana nadie hasta que conteste el último. */
    @Test fun noGanaQuienAunTieneQueContestar() {
        val p = mesa(2).ajustar(0, VIDA, -40, 0).ajustar(1, VIDA, -40, 1).marcar(0, Marca.PIERDE, 2)
        fun Partida.final() = estado().run { ganador to terminada }
        assertEquals(null to false, p.final())
        assertEquals(1 to true, p.marcar(1, Marca.SIGUE, 3).final())
        assertEquals(null to true, p.marcar(1, Marca.PIERDE, 3).final())
    }

    /** Lo contestado vale mientras dure el motivo: si se recupera y vuelve a caer, se pregunta otra vez. */
    @Test fun alRecuperarseSeOlvidaLoContestado() {
        for (marca in listOf(Marca.SIGUE, Marca.PIERDE)) {
            val p = mesa().ajustar(0, VIDA, -40, 0).marcar(0, marca, 1)
            assertEquals("Sigue bajando", p.uno(), p.ajustar(0, VIDA, -3, 9000).uno())
            val sube = p.ajustar(0, VIDA, 5, 9000)
            assertEquals(null to false, sube.uno())
            assertNull(sube.estado().jugadores[0].marca)
            assertEquals(null to true, sube.ajustar(0, VIDA, -5, 20_000).uno())
        }
        val veneno = mesa().ajustar(0, VENENO, 10, 0).ajustar(0, VIDA, -40, 1).marcar(0, Marca.SIGUE, 2).ajustar(0, VIDA, 5, 9000)
        assertEquals("Aún tiene otro motivo", null to false, veneno.uno())
        val sale = mesa().ajustar(0, VIDA, -40, 0).marcar(0, Marca.SALE, 1).ajustar(0, VIDA, 5, 9000)
        assertEquals("Quien se va no vuelve solo", Causa.SALE to false, sale.uno())
    }

    @Test fun vuelveAContar() {
        val p = mesa().ajustar(0, VIDA, -40, 0).marcar(0, Marca.SIGUE, 1).marcar(0, null, 2)
        assertEquals("Se pregunta otra vez", null to true, p.uno())
        assertEquals("Deshacer la respuesta, también", null to true, p.marcar(0, Marca.PIERDE, 3).deshacer(4).uno())
    }

    @Test fun saleDeLaPartida() =
        assertEquals(Causa.SALE, mesa().marcar(0, Marca.SALE, 0).estado().jugadores[0].causa)

    @Test fun ganaElUltimo() {
        val e = mesa(2).cae(0).estado()
        assertTrue(e.terminada)
        assertEquals(1, e.ganador)
    }

    @Test fun siCaenTodosNoGanaNadie() {
        val p = mesa(2).cae(0).cae(1)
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
