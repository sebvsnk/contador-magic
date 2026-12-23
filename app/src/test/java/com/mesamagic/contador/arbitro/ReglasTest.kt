package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReglasTest {
    private val reglas = Reglas(REGLAMENTO)

    @Test
    fun leeEdicionReglasYCapitulos() {
        assertEquals("March 3, 2031", reglas.edicion)
        assertEquals(6, reglas.cuantas)
        assertEquals("Bounce", reglas.titulo("702.2b"))
        assertEquals("Table Things", reglas.titulo("703.4c"))
        assertEquals("Nobody can push two balls at once.", reglas.texto("703.4c"))
        assertNull(reglas.texto("999.9"))
    }

    @Test
    fun buscaPorLoQueDicenYPorElGlosario() {
        assertEquals("702.2b", reglas.buscar("creatures bounce returning", 1).single().numero)
        assertEquals("Ball", reglas.buscar("round", 1).single().titulo)
        assertEquals(emptyList<Any>(), reglas.buscar("dinosaur", 3))
    }

    @Test
    fun unaReglaRenumeradaSeReconoceYUnaCambiadaNo() {
        val antes = reglas.huella("702.2b")!!
        val movida = Reglas(REGLAMENTO.replace("702.2", "702.7").replace("703.4c", "703.9d"))
        assertEquals("702.7b", movida.conHuella(antes, "702.2b"))
        val cambiada = Reglas(REGLAMENTO.replace("returns the ball", "keeps the ball"))
        assertNull(cambiada.conHuella(antes, "702.2b"))
        val otroEjemplo = Reglas(REGLAMENTO.replace("catches the ball", "drops the ball"))
        assertEquals("702.2b", otroEjemplo.conHuella(antes, "702.2b"))
    }
}
