package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParaClaudeTest {
    private fun respuesta(vararg cartas: Carta) =
        Respuesta("¿muere?", Nivel.NADA, "", emptyList(), cartas.mapIndexed { i, c -> Mencion(c, i, emptyList()) })

    @Test fun cadaCartaVaUnaVezConSusCarasYSusMedidas() {
        val vera = Carta(listOf(Cara("Vera", tipo = "Creature", texto = "Flying", fuerza = "2", resistencia = "3"), Cara("Vera's Door", tipo = "Land")))
        val texto = paraClaude(respuesta(vera, vera))
        assertTrue(texto, "Texto oficial de las cartas:\n\nVera\nCreature 2/3\nFlying\n\nVera's Door\nLand\n\nContesta en español" in texto)
        assertEquals(1, Regex("Creature 2/3").findAll(texto).count())
    }

    @Test fun sinCartasNoSeNombran() {
        val texto = paraClaude(respuesta())
        assertFalse(texto, "cartas:" in texto)
        assertTrue(texto, "«¿muere?»\n\nContesta en español" in texto)
    }
}
