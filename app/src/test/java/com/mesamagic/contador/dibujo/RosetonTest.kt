package com.mesamagic.contador.dibujo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class RosetonTest {
    private val turno = TURNO_MS.toLong()

    @Test fun seTurnanPorOrdenYVuelvenAEmpezar() {
        val alFinalDeCadaTurno = (1..7L).map { tomas(it * turno - 1, 3).last().vidriera }
        assertEquals(listOf(0, 1, 2, 0, 1, 2, 0), alFinalDeCadaTurno)
    }

    @Test fun cadaUnaSeAcercaSinSaltosHastaQueLaTapaLaSiguiente() {
        val escalas = (0 until turno + RELEVO_MS step 50).map { ms -> tomas(ms, 3).first { it.vidriera == 0 }.escala }
        assertEquals(1f, escalas.first(), 0.001f)
        assertTrue("acaba en ${escalas.last()}", escalas.last() > 1.3f)
        for ((a, b) in escalas.zipWithNext()) assertTrue("de $a a $b", b > a && b - a < 0.01f)
    }

    /** La que llega aparece poco a poco por encima de la otra, que sigue entera hasta que la tapa: nunca se ve el fondo. */
    @Test fun elRelevoEsUnFundido() {
        val (vieja, nueva) = tomas(turno + RELEVO_MS / 2, 3)
        assertEquals(0 to 1, vieja.vidriera to nueva.vidriera)
        assertEquals(1f, vieja.alfa, 0f)
        assertEquals(0.5f, nueva.alfa, 0.01f)
        assertEquals(listOf(1), tomas(turno + RELEVO_MS, 3).map { it.vidriera })
        assertEquals(1f, tomas(turno + RELEVO_MS, 3).single().alfa, 0f)
    }

    @Test fun laPrimeraSaleDelFondoOscuro() {
        assertEquals(0f, tomas(0, 3).single().alfa, 0f)
        assertEquals(1f, tomas(RELEVO_MS.toLong(), 3).single().alfa, 0f)
    }

    /** El giro no se para ni salta al cambiar de vidriera ni al completar la vuelta. */
    @Test fun giraSiempreIgual() {
        for (ms in 0L..200_000L step 40) {
            val paso = (giro(ms + 40) - giro(ms) + 360) % 360
            assertEquals("en $ms", giro(40), paso, 0.01f)
        }
        assertTrue(giro(1000) > 0)
    }

    @Test fun cubreLaPantallaEnCualquierPostura() {
        for ((ancho, alto) in listOf(1280f to 800f, 2400f to 1080f, 1024f to 768f)) {
            val medio = ladoDelRoseton(ancho, alto) / 2
            for (grados in 0..359) for ((x, y) in listOf(ancho to alto, ancho to -alto)) {
                val a = Math.toRadians(grados.toDouble())
                val (px, py) = x / 2 * cos(a) - y / 2 * sin(a) to x / 2 * sin(a) + y / 2 * cos(a)
                assertTrue("$ancho × $alto a $grados°", abs(px) <= medio + 0.01 && abs(py) <= medio + 0.01)
            }
        }
    }
}
