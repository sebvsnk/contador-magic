package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.VENENO
import com.mesamagic.contador.juego.Contador.VIDA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AzarTest {
    private val azar = Random(1)

    private fun Partida.tirar(que: Azar, hora: Long = 0) = tirar(que, azar, hora)
    private fun Partida.salen(que: Azar) = List(500) { (tirar(que).cambios.last() as Tirada).resultado }.toSortedSet().toList()

    @Test fun salenTodasLasCarasYNingunaOtra() {
        for ((que, caras) in listOf(Azar.D4 to 4, Azar.D6 to 6, Azar.D8 to 8, Azar.D10 to 10, Azar.D12 to 12, Azar.D20 to 20)) {
            assertEquals((1..caras).toList(), mesa().salen(que))
        }
        assertEquals("1 es cara y 2 es sello", listOf(1, 2), mesa().salen(Azar.MONEDA))
    }

    @Test fun elRivalNoTieneElTurnoNiEstaEliminado() {
        val p = mesa(6, empieza = 3)
        assertEquals(listOf(0, 1, 2, 4, 5), p.salen(Azar.RIVAL))
        assertEquals(listOf(0, 2, 4), p.ajustar(1, VIDA, -40, 0).marcar(5, Marca.SALE, 0).salen(Azar.RIVAL))
        assertEquals("Si cae en su propio turno", listOf(0, 1, 2, 4, 5), p.ajustar(3, VENENO, 10, 0).salen(Azar.RIVAL))
    }

    @Test fun sinRivalesNoPasaNada() {
        val p = mesa(2).ajustar(1, VIDA, -40, 0)
        assertEquals(p, p.tirar(Azar.RIVAL))
        assertEquals(emptyList<Int>(), p.estado().posibles(Azar.RIVAL))
    }

    @Test fun tirarNoCambiaLosNumeros() {
        val p = mesa().ajustar(1, VIDA, -3, 0).pasarTurno(1)
        assertEquals(p.estado(), p.tirar(Azar.D20).tirar(Azar.RIVAL).estado())
    }

    @Test fun deshacerSeSaltaLasTiradas() {
        val p = mesa().ajustar(0, VIDA, -3, 0).tirar(Azar.D6).tirar(Azar.D6).deshacer(5)
        assertEquals(40, p.estado().jugadores[0].vida)
        assertEquals(listOf(false, false, true), p.historial().single().lineas.map { it.anulada })
        assertEquals(p, p.deshacer(6))
        val soloTiradas = mesa().tirar(Azar.D6)
        assertEquals(soloTiradas, soloTiradas.deshacer(1))
    }

    /** Uno tira mientras otro se resta vidas: sus toques siguen siendo un solo cambio, y su «−3» sigue a la vista. */
    @Test fun unaTiradaNoParteLosToquesDeOtro() {
        val p = mesa().ajustar(0, VIDA, -2, 0).tirar(Azar.MONEDA, 100)
        assertEquals(-2, p.aviso(0, 200))
        val q = p.ajustar(0, VIDA, -1, 300)
        assertEquals(-3, q.aviso(0, 400))
        assertEquals(listOf("Jugador 1 pierde 3 vidas"), q.historial().single().lineas.filter { it.cambio is Ajuste }.map { it.texto })
        assertEquals(40, q.deshacer(500).estado().jugadores[0].vida)
    }

    @Test fun textosDelHistorial() {
        val config = mesa(3).config.copy(jugadores = listOf(Jugador(), Jugador(), Jugador("Leo")))
        fun texto(que: Azar, resultado: Int) =
            Partida(config, listOf(Tirada(1, 0, que, resultado))).historial().single().lineas.single().also {
                assertNull(it.antes)
                assertNull(it.despues)
            }.texto
        assertEquals("Moneda: cara", texto(Azar.MONEDA, 1))
        assertEquals("Moneda: sello", texto(Azar.MONEDA, 2))
        assertEquals("Dado de 20: 17", texto(Azar.D20, 17))
        assertEquals("Rival al azar: Leo", texto(Azar.RIVAL, 2))
    }

    @Test fun trasDeshacerUnTurnoLaTiradaVaEnElDeAntes() {
        val p = mesa().ajustar(0, VIDA, -1, 0).pasarTurno(1).tirar(Azar.D4).deshacer(2).tirar(Azar.D8)
        val grupos = p.historial()
        assertEquals(listOf(0 to false, 1 to true, 0 to false), grupos.map { it.jugador to it.anulado })
        assertEquals(listOf(Azar.D8, Azar.D4), grupos.take(2).map { (it.lineas.single().cambio as Tirada).que })
        assertTrue(grupos.flatMap { it.lineas }.none { it.anulada })
    }
}
