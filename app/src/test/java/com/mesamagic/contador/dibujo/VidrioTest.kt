package com.mesamagic.contador.dibujo

import org.junit.Assert.assertEquals
import org.junit.Test

class VidrioTest {
    @Test fun coloresDeLaMaqueta() {
        vidrio(0, false, 2).run {
            assertEquals(28, facetas.size)
            assertEquals("M0 150L-1584 373L-1530 -318Z", facetas[0].trazo)
            assertEquals(
                listOf(0xFF1B4F7B, 0xFF386F9C, 0xFF1A4C76),
                listOf(facetas[0].color, facetas[1].color, forma.color),
            )
        }
        assertEquals(0xFF6AAB7C, vidrio(2, false, 0).forma.color)
        assertEquals(0xFF797380, vidrio(5, false, 0).forma.color)
        vidrio(1, true, 2).run {
            assertEquals(30, facetas.size)
            assertEquals(0xFF40434A, facetas[0].color)
            assertEquals(8, esquirlas.size)
        }
    }

    /** Sin repisa, el cristal se ve entero: las facetas dan toda la vuelta. */
    @Test fun lasFacetasDanLaVuelta() {
        for (jugador in 0..5) {
            val rayos = vidrio(jugador, false, 0).facetas.filterIndexed { i, _ -> i % 2 == 0 }.map { it.trazo.split("L", "Z") }
            assertEquals("Jugador ${jugador + 1}", rayos.first()[1], rayos.last()[2])
        }
    }

    @Test fun soloElSextoTieneLuna() =
        assertEquals(listOf(5), (0..5).filter { vidrio(it, false, 0).luna != null })

    @Test fun elPetaloDelTurnoVaEncendido() {
        val p = petalos(6, 0)
        assertEquals(0xFF1D5B8F, p[0].color)
        assertEquals(
            "M120.0 80.0L155.0 80.0A75 75 0 0 1 117.5 145.0L100.0 114.6A40 40 0 0 0 120.0 80.0Z",
            p[0].trazo,
        )
    }
}
