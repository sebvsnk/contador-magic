package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.IMPUESTO
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VENENO
import com.mesamagic.contador.juego.Contador.VIDA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistorialTest {
    private fun Partida.ultima() = historial().first()
    private fun texto(p: Partida) = p.ultima().run { listOf(texto, antes, despues) }

    @Test fun textos() {
        assertEquals(listOf("Jugador 1 gana 2 vidas", "40", "42"), texto(mesa().ajustar(0, VIDA, 2, 0)))
        assertEquals("Jugador 1 pierde 1 vida", mesa().ajustar(0, VIDA, -1, 0).ultima().texto)
        val c = mesa().ajustar(1, COMANDANTE, 6, 0, 3)
        assertEquals(listOf("Jugador 2 recibe 6 del comandante de Jugador 4", "40", "34"), texto(c))
        assertEquals(
            "Corrección: 2 menos de daño de comandante a Jugador 2",
            c.ajustar(1, COMANDANTE, -2, 9000, 3).ultima().texto,
        )
        assertEquals(listOf("Jugador 1 recibe 2 de veneno", "0", "2"), texto(mesa().ajustar(0, VENENO, 2, 0)))
        assertEquals("Jugador 1 recibe 2 de radiación", mesa().ajustar(0, RADIACION, 2, 0).ultima().texto)
        assertEquals(
            listOf("Jugador 1 vuelve a lanzar su comandante", "+0", "+2"),
            texto(mesa().ajustar(0, IMPUESTO, 1, 0)),
        )
        assertEquals("Jugador 1 sale de la partida", mesa().marcar(0, Marca.SALE, 0).ultima().texto)
        assertEquals("Jugador 1 pierde la partida", mesa().marcar(0, Marca.PIERDE, 0).ultima().texto)
        assertEquals("Jugador 1 sigue en juego", mesa().marcar(0, Marca.SIGUE, 0).ultima().texto)
    }

    @Test fun textosDeCorreccion() {
        val p = mesa().ajustar(0, VENENO, 3, 0).ajustar(0, RADIACION, 3, 0).ajustar(0, IMPUESTO, 3, 0)
        assertEquals("Jugador 1 lanza su comandante 3 veces más", p.ultima().texto)
        assertEquals("Jugador 1 pierde 2 de veneno", p.ajustar(0, VENENO, -2, 9000).ultima().texto)
        assertEquals("Jugador 1 se quita 2 de radiación", p.ajustar(0, RADIACION, -2, 9000).ultima().texto)
        assertEquals("Corrección del impuesto de Jugador 1", p.ajustar(0, IMPUESTO, -1, 9000).ultima().texto)
        val sigue = p.marcar(0, Marca.SIGUE, 9000)
        assertEquals("Jugador 1 vuelve a contar", sigue.marcar(0, null, 9000).ultima().texto)
    }

    @Test fun textoDeLaMolida() {
        val p = mesa().ajustar(1, RADIACION, 3, 0).moler(1, 2, 2)
        assertEquals(listOf("Jugador 2 muele 3 por radiación y pierde 2 vidas", "40", "38"), texto(p))
    }

    @Test fun loNuevoVaArriba() {
        val p = mesa().ajustar(0, VIDA, -1, 0).ajustar(1, VIDA, -2, 2).ajustar(2, VIDA, -3, 3)
        assertEquals(
            listOf("Jugador 3 pierde 3 vidas", "Jugador 2 pierde 2 vidas", "Jugador 1 pierde 1 vida"),
            p.historial().map { it.texto },
        )
    }

    @Test fun loDeshechoQuedaTachadoConSusValores() {
        val p = mesa().ajustar(0, VIDA, -1, 0).ajustar(0, VENENO, 1, 0).deshacer(9).deshacer(9)
        assertEquals(listOf(true, true), p.historial().map { it.anulada })
        assertEquals("40" to "39", p.historial().last().run { antes to despues })
    }

    /** No se enseñan, y tampoco descuadran los números de lo que se deshace con uno en medio. */
    @Test fun losTurnosDeAntesNoSalen() {
        val p = mesa().ajustar(0, VIDA, -1, 0).conTurno(1).ajustar(1, VIDA, -2, 2).conTurno(2)
            .deshacer(3).deshacer(4).ajustar(0, VIDA, -5, 9000)
        assertEquals(
            listOf(
                listOf("Jugador 1 pierde 5 vidas", "40", "35", false),
                listOf("Jugador 2 pierde 2 vidas", "40", "38", true),
                listOf("Jugador 1 pierde 1 vida", "40", "39", true),
            ),
            p.historial().map { listOf(it.texto, it.antes, it.despues, it.anulada) },
        )
        assertEquals(35, p.estado().jugadores[0].vida)
    }

    @Test fun aviso() {
        val p = mesa().ajustar(0, VIDA, 5, 1000).ajustar(1, COMANDANTE, 7, 1000, 0)
        assertEquals(listOf(5, -7, null), listOf(p.aviso(0, 3499), p.aviso(1, 1000), p.aviso(0, 3500)))
        assertNull(p.deshacer(1100).aviso(1, 1200))
    }
}
