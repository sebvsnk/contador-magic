package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextoTest {
    @Test
    fun troceaQuitandoTildesSignosYPasandoNumerosACifras() {
        assertEquals(listOf("que", "pasa", "con", "4", "danos"), trocear("¿Qué pasa con cuatro daños?"))
        assertEquals(listOf("mas", "1", "mas", "1"), trocear("+1/+1"))
        assertEquals(listOf("menos", "1", "menos", "1"), trocear("−1/−1"))
        assertEquals(emptyList<String>(), trocear("  ¿…? "))
    }

    @Test
    fun suenaIgualAunqueSeEscribaDistinto() {
        assertEquals(sonido("vaca"), sonido("baca"))
        assertEquals(sonido("hoja"), sonido("oja"))
        assertEquals(sonido("cazar"), sonido("casar"))
        assertNotEquals(sonido("mina"), sonido("tina"))
    }

    @Test
    fun loParecidoSeMideYLoLejanoNoLlega() {
        assertEquals(1.0, parecido("dragon", "dragon", 0.8), 0.0)
        assertTrue(parecido("dragon", "dracon", 0.8) >= 0.8)
        assertEquals(0.0, parecido("dragon", "conejo", 0.8), 0.0)
    }
}
