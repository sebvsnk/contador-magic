package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.VIDA
import org.junit.Assert.assertEquals
import org.junit.Test

class DeshacerTest {
    @Test fun anulaElUltimoSinBorrarlo() {
        val p = mesa().ajustar(0, VIDA, -3, 0).ajustar(1, VIDA, -1, 0).deshacer(5)
        assertEquals(listOf(37, 40), p.estado().jugadores.take(2).map { it.vida })
        assertEquals(3, p.cambios.size)
    }

    @Test fun deshaceTurnosYSeRepiteHastaElPrincipio() {
        val p = mesa(2).pasarTurno(0).pasarTurno(0).ajustar(0, VIDA, -1, 0)
        assertEquals(1, p.deshacer(1).deshacer(1).estado().ronda)
        val q = (1..3).fold(p) { x, _ -> x.deshacer(1) }
        assertEquals(mesa(2).estado(), q.estado())
        assertEquals(q, q.deshacer(2))
    }

    @Test fun trasDeshacerNoSeAgrupaConLoAnulado() {
        val p = mesa().ajustar(0, VIDA, -1, 0).deshacer(10).ajustar(0, VIDA, -1, 20)
        assertEquals(3, p.cambios.size)
        assertEquals(39, p.estado().jugadores[0].vida)
    }
}
