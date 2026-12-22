package com.mesamagic.contador.dibujo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EncuadreTest {
    private fun cerca(e: List<Double>, r: Encuadre) =
        e.zip(listOf(r.x, r.y, r.ancho, r.alto)).forEach { (a, b) -> assertEquals(a, b.toDouble(), 0.05) }

    /** Con el recorte de Scryfall y las cuentas de la maqueta, con la cara en el centro y al 20 %. */
    @Test fun seisJugadoresComoEnLaMaqueta() {
        cerca(listOf(-285.8, -41.46, 571.6, 417.29), encuadre(sitios(6)[0], 626, 457))
        cerca(listOf(-248.0, -10.42, 496.0, 362.1), encuadre(sitios(6)[1], 626, 457))
    }

    @Test fun laCaraBajaSoloDondeTapaElRoseton() {
        fun cara(n: Int, jugador: Int) = encuadre(sitios(n)[jugador], 626, 457).run { y + 0.2 * alto }
        val esperadas = mapOf(2 to listOf(62, 62), 3 to listOf(42, 42, 62), 4 to List(4) { 42 }, 5 to listOf(42, 62, 42, 42, 42),
            6 to listOf(42, 62, 42, 42, 62, 42))
        for ((n, caras) in esperadas) caras.forEachIndexed { i, y ->
            assertEquals("Jugador ${i + 1} de $n", y.toDouble(), cara(n, i), 0.01)
        }
    }

    @Test fun cubreElCristalSinDeformar() {
        val formas = listOf(626 to 457, 457 to 626, 1000 to 200, 300 to 300)
        for (n in 2..6) for (s in sitios(n)) for ((ancho, alto) in formas) encuadre(s, ancho, alto).run {
            val caso = "Jugador ${s.jugador + 1} de $n, $ancho × $alto"
            assertEquals(caso, ancho.toDouble() / alto, (this.ancho / this.alto).toDouble(), 0.001)
            assertTrue(caso, x <= -s.medio && x + this.ancho >= s.ancho - s.medio)
            assertTrue(caso, y <= 0 && y + this.alto >= 212)
        }
    }
}
