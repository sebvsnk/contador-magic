package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Gana.LO_DE_TODOS
import com.mesamagic.contador.juego.Gana.LO_DE_UNO
import com.mesamagic.contador.juego.Gana.NADA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class CadaRivalTest {
    private val Partida.vidas get() = estado().jugadores.map { it.vida }

    @Test fun pierdeCadaRivalYGanaLoElegido() {
        assertEquals(listOf(37, 40, 37, 37), mesa().quitarACadaRival(1, 3, NADA, 0).vidas)
        assertEquals(listOf(37, 43, 37, 37), mesa().quitarACadaRival(1, 3, LO_DE_UNO, 0).vidas)
        assertEquals(listOf(37, 49, 37, 37), mesa().quitarACadaRival(1, 3, LO_DE_TODOS, 0).vidas)
    }

    @Test fun losEliminadosNiPierdenNiCuentan() {
        val p = mesa().cae(3).quitarACadaRival(0, 2, LO_DE_TODOS, 1)
        assertEquals(listOf(44, 38, 38, 0), p.vidas)
        val angel = mesa().ajustar(3, VIDA, -40, 0).marcar(3, Marca.SIGUE, 1).quitarACadaRival(0, 2, LO_DE_TODOS, 2)
        assertEquals("Quien sigue en juego a 0 sí pierde", listOf(46, 38, 38, -2), angel.vidas)
    }

    @Test fun seDeshaceDeUnaVez() {
        val p = mesa().ajustar(2, VIDA, -5, 0)
        assertEquals(p.estado(), p.quitarACadaRival(1, 3, LO_DE_TODOS, 1).deshacer(2).estado())
    }

    @Test fun sinRivalesOEliminadoNoPasaNada() {
        val sola = mesa(2).cae(1)
        assertEquals(sola, sola.quitarACadaRival(0, 3, NADA, 1))
        val caido = mesa().cae(1)
        assertEquals(caido, caido.quitarACadaRival(1, 3, NADA, 1))
        assertThrows(IllegalArgumentException::class.java) { mesa().quitarACadaRival(1, 0, NADA, 1) }
    }

    @Test fun avisaEnTodosLosPanelesUnRato() {
        val p = mesa().cae(3).quitarACadaRival(0, 3, LO_DE_TODOS, 9000)
        assertEquals(listOf(6, -3, -3, null), List(4) { p.aviso(it, 9100) })
        assertEquals(List(4) { null }, List(4) { p.aviso(it, 9000 + AGRUPAR_MS) })
        assertNull("Sin ganar nada", mesa().quitarACadaRival(0, 3, NADA, 0).aviso(0, 100))
        assertNull("Deshecho", p.deshacer(9100).aviso(1, 9200))
    }

    /** Los toques sueltos de antes y de después son cambios aparte, y el aviso es del último. */
    @Test fun noSeJuntaConLosToques() {
        val p = mesa().ajustar(1, VIDA, -1, 0).quitarACadaRival(0, 3, NADA, 100).ajustar(1, VIDA, -1, 200)
        assertEquals(-1, p.aviso(1, 300))
        assertEquals("El toque de otro no lo quita", -3, p.aviso(2, 300))
        assertEquals(
            listOf("Jugador 2 pierde 1 vida", "Jugador 1 quita 3 vidas a cada rival", "Jugador 2 pierde 1 vida"),
            p.historial().map { it.texto },
        )
        assertEquals(36, p.deshacer(400).vidas[1])
    }

    @Test fun textosDelHistorial() {
        fun linea(p: Partida) = p.historial().single()
        linea(mesa().quitarACadaRival(1, 3, LO_DE_TODOS, 0)).run {
            assertEquals("Jugador 2 quita 3 vidas a cada rival y gana 9", texto)
            assertEquals("40" to "49", antes to despues)
        }
        linea(mesa(2).quitarACadaRival(1, 1, NADA, 0)).run {
            assertEquals("Jugador 2 quita 1 vida a Jugador 1", texto)
            assertNull(antes)
        }
    }

    @Test fun recuerdaLoUltimoDeCadaUno() {
        val p = mesa().quitarACadaRival(1, 3, LO_DE_TODOS, 0).quitarACadaRival(2, 5, NADA, 1)
        fun ultimo(p: Partida, i: Int) = p.ultimoCadaRival(i)?.let { it.cantidad to it.comoGana }
        assertEquals(3 to LO_DE_TODOS, ultimo(p, 1))
        assertEquals(5 to NADA, ultimo(p, 2))
        assertNull(ultimo(p, 0))
        assertNull("Lo deshecho no cuenta", ultimo(p.deshacer(3), 2))
        assertEquals("Con un rival, es lo mismo", 2 to LO_DE_UNO, ultimo(mesa(2).quitarACadaRival(0, 2, LO_DE_TODOS, 0), 0))
    }

    @Test fun puedeAcabarLaPartida() {
        val sinContestar = mesa().quitarACadaRival(2, 40, NADA, 0)
        assertEquals("A cada uno se le pregunta", listOf(true, true, false, true), sinContestar.estado().jugadores.map { it.duda })
        val p = listOf(0, 1, 3).fold(sinContestar) { q, i -> q.marcar(i, Marca.PIERDE, 1) }
        assertEquals(2, p.estado().ganador)
        assertEquals(emptyList<Int>(), p.estado().rivales(2))
    }
}
