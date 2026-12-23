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

    @Test fun seRepiteHastaElPrincipio() {
        val p = mesa(2).ajustar(1, VIDA, -2, 0).marcar(0, Marca.SALE, 1).ajustar(0, VIDA, -1, 2)
        val q = (1..3).fold(p) { x, _ -> x.deshacer(3) }
        assertEquals(mesa(2).estado(), q.estado())
        assertEquals(q, q.deshacer(4))
    }

    /** No se ven, así que un «Deshacer» que solo anulara uno parecería no hacer nada. */
    @Test fun losTurnosDeAntesSeSaltan() {
        val p = mesa().ajustar(0, VIDA, -3, 0).conTurno(1).conTurno(2).deshacer(5)
        assertEquals(mesa().estado(), p.estado())
        assertEquals(p, p.deshacer(6))
        val soloTurnos = mesa().conTurno(1)
        assertEquals(soloTurnos, soloTurnos.deshacer(1))
    }

    @Test fun trasDeshacerNoSeAgrupaConLoAnulado() {
        val p = mesa().ajustar(0, VIDA, -1, 0).deshacer(10).ajustar(0, VIDA, -1, 20)
        assertEquals(3, p.cambios.size)
        assertEquals(39, p.estado().jugadores[0].vida)
    }
}
