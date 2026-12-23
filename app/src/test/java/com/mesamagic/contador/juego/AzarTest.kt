package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.VIDA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test fun seSorteaEntreTodosLosQueSiguen() {
        val p = mesa(6, empieza = 3)
        assertEquals("También quien empieza", listOf(0, 1, 2, 3, 4, 5), p.salen(Azar.JUGADOR))
        assertEquals(listOf(0, 2, 3, 4), p.ajustar(1, VIDA, -40, 0).marcar(5, Marca.SALE, 0).salen(Azar.JUGADOR))
    }

    @Test fun siNoQuedaNadieNoPasaNada() {
        val p = mesa(2).ajustar(0, VIDA, -40, 0).ajustar(1, VIDA, -40, 0)
        assertEquals(p, p.tirar(Azar.JUGADOR))
        assertEquals(emptyList<Int>(), p.estado().posibles(Azar.JUGADOR))
    }

    @Test fun tirarNoCambiaLosNumeros() {
        val p = mesa().ajustar(1, VIDA, -3, 0)
        assertEquals(p.estado(), p.tirar(Azar.D20).tirar(Azar.JUGADOR).estado())
    }

    @Test fun deshacerSeSaltaLasTiradas() {
        val p = mesa().ajustar(0, VIDA, -3, 0).tirar(Azar.D6).tirar(Azar.D6).deshacer(5)
        assertEquals(40, p.estado().jugadores[0].vida)
        assertEquals(listOf(false, false, true), p.historial().map { it.anulada })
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
        assertEquals(listOf("Jugador 1 pierde 3 vidas"), q.historial().filter { it.cambio is Ajuste }.map { it.texto })
        assertEquals(40, q.deshacer(500).estado().jugadores[0].vida)
    }

    @Test fun textosDelHistorial() {
        val config = mesa(3).config.copy(jugadores = listOf(Jugador(), Jugador(), Jugador("Leo")))
        fun texto(que: Azar, resultado: Int) =
            Partida(config, listOf(Tirada(1, 0, que, resultado))).historial().single().also {
                assertNull(it.antes)
                assertNull(it.despues)
            }.texto
        assertEquals("Moneda: cara", texto(Azar.MONEDA, 1))
        assertEquals("Moneda: sello", texto(Azar.MONEDA, 2))
        assertEquals("Dado de 20: 17", texto(Azar.D20, 17))
        assertEquals("Jugador al azar: Leo", texto(Azar.JUGADOR, 2))
    }
}
