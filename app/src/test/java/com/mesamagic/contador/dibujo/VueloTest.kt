package com.mesamagic.contador.dibujo

import com.mesamagic.contador.juego.Azar
import kotlin.math.hypot
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val CENTRO = 640f to 400f

class VueloTest {
    private val parado = cuerpo(Azar.D20).parado(17)
    private fun vuelos() = List(200) { rueda(960f to 880f, CENTRO, parado, Random(it)) } + salto(CENTRO, parado)

    @Test fun acabaEnElCentroConElNumeroQueHaSalido() {
        for (vuelo in vuelos()) for (t in listOf(1f, 1.2f)) vuelo(t).run {
            assertEquals(640f, x, 0.01f)
            assertEquals(400f, y, 0.01f)
            if (t == 1f) assertEquals(0f, alto, 0f)
            assertEquals(parado, giro)
        }
    }

    @Test fun entraDesdeSuSitioYNoSeVaPorOtroLado() {
        for (seed in 0..200) {
            val vuelo = rueda(960f to 880f, CENTRO, parado, Random(seed))
            assertEquals(880f, vuelo(0f).y, 0.01f)
            for (i in 0..100) vuelo(i / 100f).run {
                assertTrue("$x", x in 500f..1100f)
                assertTrue("$y", y in 310f..881f)
                assertTrue("$alto", alto in 0f..1f)
            }
        }
    }

    /** Sin saltos entre fotogramas, tampoco al pararse: el último tramo tiene que ir despacio. */
    @Test fun seMueveSinTirones() {
        val cuadros = 117
        for (vuelo in vuelos().dropLast(1)) {
            val poses = List(cuadros + 1) { vuelo(it / cuadros.toFloat()) }
            poses.zipWithNext().forEachIndexed { i, (a, b) ->
                assertTrue(hypot(a.x - b.x, a.y - b.y) < 16)
                val gira = (a.giro * EJE_Z - b.giro * EJE_Z).largo
                assertTrue("En $i gira $gira", gira < if (i > cuadros - 6) 0.06f else 0.45f)
            }
        }
    }

    /** Hacia donde avanza: si va hacia arriba, lo que mira a quien juega se va hacia arriba. */
    @Test fun ruedaHaciaDondeAvanza() {
        val vuelo = rueda(640f to 880f, CENTRO, parado, object : Random() {
            override fun nextBits(bitCount: Int) = if (bitCount == 24) 1 shl 23 else 0
        })
        val (a, b) = vuelo(0.2f).giro to vuelo(0.205f).giro
        // El giro entre los dos momentos, aplicado al punto más alto.
        val paso = b * Giro(Vec(a.a.x, a.b.x, a.c.x), Vec(a.a.y, a.b.y, a.c.y), Vec(a.a.z, a.b.z, a.c.z))
        assertTrue("${paso * EJE_Z}", (paso * EJE_Z).y > 0.02f)
    }
}
