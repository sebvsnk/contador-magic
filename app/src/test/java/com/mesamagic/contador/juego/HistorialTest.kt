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
    private fun Partida.ultima() = historial().first().lineas.first()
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
        val p = mesa().ajustar(1, RADIACION, 3, 0).pasarTurno(1)
        assertEquals("Jugador 2 muele 3 por radiación y pierde 2 vidas", p.moler(2, 2).ultima().texto)
        assertEquals("Jugador 2 muele 3 por radiación y no pierde vidas", p.moler(0, 2).ultima().texto)
    }

    @Test fun cadaTurnoEncabezaSusCambiosYLoNuevoVaArriba() {
        val p = mesa().ajustar(0, VIDA, -1, 0).pasarTurno(1).ajustar(1, VIDA, -2, 2).ajustar(2, VIDA, -3, 3)
        val h = p.historial()
        assertEquals(listOf(1, 0), h.map { it.jugador })
        assertEquals(listOf("Jugador 3 pierde 3 vidas", "Jugador 2 pierde 2 vidas"), h[0].lineas.map { it.texto })
    }

    @Test fun loDeshechoQuedaTachadoConSusValores() {
        val p = mesa().ajustar(0, VIDA, -1, 0).ajustar(0, VENENO, 1, 0).deshacer(9).deshacer(9)
        assertEquals(listOf(true, true), p.historial().single().lineas.map { it.anulada })
        assertEquals("40" to "39", p.historial().single().lineas.last().run { antes to despues })
    }

    @Test fun unTurnoDeshechoSeMarcaYSeVuelveAlAnterior() {
        val h = mesa().pasarTurno(0).deshacer(1).ajustar(0, VIDA, -1, 2).historial()
        assertEquals(listOf(0 to false, 1 to true), h.map { it.jugador to it.anulado })
    }

    @Test fun repetirUnTurnoDeshechoAbreOtroGrupo() {
        val h = mesa().pasarTurno(0).ajustar(1, VIDA, -1, 0).deshacer(1).deshacer(1).pasarTurno(2).historial()
        assertEquals(listOf(1 to false, 1 to true), h.map { it.jugador to it.anulado })
        assertEquals(listOf(0, 1), h.map { it.lineas.size })
    }

    @Test fun aviso() {
        val p = mesa().ajustar(0, VIDA, 5, 1000).ajustar(1, COMANDANTE, 7, 1000, 0)
        assertEquals(listOf(5, -7, null), listOf(p.aviso(0, 3499), p.aviso(1, 1000), p.aviso(0, 3500)))
        assertNull(p.deshacer(1100).aviso(1, 1200))
    }
}
