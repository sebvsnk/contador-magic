package com.mesamagic.contador.juego

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecientesTest {
    private val arte = Arte("1", "https://imagenes.invalid/1.jpg", "Alguien")

    private fun jugada(vararg comandantes: Jugador) = Config(Formato.COMMANDER, 40, comandantes.toList(), empieza = 0)
    private fun con(comandante: String, arte: Arte? = null) = Jugador("Ana", comandante, arte)

    @Test fun losUltimosJugadosVanDelanteYNoSeRepiten() {
        val antes = emptyList<Reciente>().con(jugada(con("Ondra", arte), con("Vito")))
        assertEquals(listOf(Reciente("Ondra", arte), Reciente("Vito")), antes)
        val ahora = antes.con(jugada(con("Atraxa"), Jugador("Sin comandante"), con("vito ")))
        assertEquals(listOf("Atraxa", "vito", "Ondra"), ahora.map { it.comandante })
    }

    @Test fun siSeEscribioAManoSigueConSuIlustracion() {
        val antes = listOf(Reciente("Ondra", arte))
        assertEquals(listOf(Reciente("ondra", arte)), antes.con(jugada(con("ondra"))))
    }

    @Test fun losMazosVanPorOrdenAlfabeticoYNoSeRepiten() {
        val mazos = listOf(Reciente("Vito"), Reciente("ondra")).fold(emptyList<Reciente>()) { m, r -> m.conMazo(r) }
        assertEquals(listOf("ondra", "Vito"), mazos.map { it.comandante })
        assertEquals("Con la nueva ilustración", listOf(Reciente("Ondra", arte), Reciente("Vito")), mazos.conMazo(Reciente("Ondra", arte)))
        assertEquals("Sin ella, conserva la que tenía", arte, mazos.conMazo(Reciente("Ondra", arte)).conMazo(Reciente("ondra")).first().arte)
        assertTrue(mazos.tiene("VITO"))
        assertEquals(listOf("ondra"), mazos.sinMazo("vito").map { it.comandante })
        assertFalse(mazos.sinMazo("vito").tiene("Vito"))
    }

    @Test fun soloSeGuardanUnosCuantos() {
        val todos = (1..20).fold(emptyList<Reciente>()) { r, i -> r.con(jugada(con("Carta $i"))) }
        assertEquals((20 downTo 9).map { "Carta $it" }, todos.map { it.comandante })
    }
}
