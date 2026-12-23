package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LexicoTest {
    private val lexico = Lexico(
        """
        # comentario
        volar! : vuel*, volar : flying : Vuela
        primero! : dana primero : first strike : Daña primero
        dano : dano, dana : damage : Daño
        a-la-vez : =a =la =vez : simultaneously : A la vez
        """.trimIndent(),
    )

    private fun leer(frase: String) = lexico.leer(trocear(frase)).let { l -> l.conceptos.map { it.id } to l.sueltas }

    @Test
    fun ganaLaFormaMasLargaYLoDemasQuedaSuelto() {
        assertEquals(listOf("primero", "volar") to listOf("dragon"), leer("El dragón daña primero y vuela"))
        assertEquals(listOf("dano") to emptyList<String>(), leer("¿Cuánto daña?"))
    }

    @Test
    fun lasPalabrasCorrientesSoloCuentanSiSePiden() {
        assertEquals(listOf("a-la-vez") to emptyList<String>(), leer("todos a la vez"))
        assertEquals(emptyList<String>() to emptyList<String>(), leer("la vez que"))
    }

    @Test
    fun unaFormaVaciaNoSeAdmite() {
        assertThrows(IllegalArgumentException::class.java) { Lexico("x : a la : x : X") }
    }
}
