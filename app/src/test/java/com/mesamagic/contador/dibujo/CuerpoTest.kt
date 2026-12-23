package com.mesamagic.contador.dibujo

import com.mesamagic.contador.juego.Azar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val DADOS = Azar.entries - Azar.MONEDA - Azar.JUGADOR

class CuerpoTest {
    @Test fun cadaDadoTieneSusCarasYSusLados() {
        val lados = mapOf(Azar.D4 to 3, Azar.D6 to 4, Azar.D8 to 3, Azar.D10 to 4, Azar.D12 to 5, Azar.D20 to 3)
        for (que in DADOS) assertEquals("$que", List(que.caras) { lados[que] }, cuerpo(que).caras.map { it.vertices.size })
    }

    @Test fun losDadosEstanCerrados() {
        for (que in DADOS) {
            val lados = cuerpo(que).caras.flatMap { c -> c.vertices.indices.map { setOf(c.vertices[it], c.vertices[(it + 1) % c.vertices.size]) } }
            assertTrue("$que", lados.groupingBy { it }.eachCount().values.all { it == 2 })
        }
    }

    @Test fun estanTodosLosNumerosYLosOpuestosSumanLoMismo() {
        for (que in DADOS - Azar.D4) {
            val caras = cuerpo(que).caras
            assertEquals("$que", (1..que.caras).toList(), caras.map { it.marcas.single().numero }.sorted())
            for (cara in caras) {
                val otra = caras.single { it.normal.punto(cara.normal) < -0.999f }
                assertEquals("$que", que.caras + 1, cara.marcas[0].numero + otra.marcas[0].numero)
            }
        }
    }

    @Test fun paradoEnsenaElNumeroQueHaSalido() {
        for (que in DADOS - Azar.D4) for (n in 1..que.caras) {
            val giro = cuerpo(que).parado(n)
            val frente = cuerpo(que).caras.maxBy { (giro * it.normal).z }
            assertEquals("$que", n, frente.marcas[0].numero)
            assertTrue("$que: el $n queda de lado", (giro * frente.normal).z > 0.9f)
            assertTrue("$que: el $n queda torcido", (giro * frente.marcas[0].arriba).y > 0.9f)
        }
    }

    /** En el de 4 se ven tres caras, y en las tres el número de la punta es el que ha salido. */
    @Test fun elDeCuatroSeLeeEnLaPunta() {
        for (n in 1..4) {
            val giro = cuerpo(Azar.D4).parado(n)
            val visibles = cuerpo(Azar.D4).caras.filter { (giro * it.normal).z > 0 }
            assertEquals(3, visibles.size)
            for (cara in visibles) assertEquals(n, cara.marcas.maxBy { (giro * it.centro).z }.numero)
            val abajo = visibles.minBy { (giro * it.centro).y }
            assertTrue("El $n queda torcido", (giro * abajo.marcas.single { it.numero == n }.arriba).y > 0.3f)
        }
    }

    @Test fun losNumerosCabenEnSuCara() {
        for (que in DADOS) for (cara in cuerpo(que).caras) for (marca in cara.marcas) {
            // Una cifra mide de alto unos 0,66 de su letra, y dos, de ancho, casi lo mismo.
            val lejos = marca.cuerpo * 0.33f
            val v = cara.vertices
            for (i in v.indices) {
                val lado = (v[(i + 1) % v.size] - v[i]).unitario()
                val dentro = cara.normal.cruz(lado).punto(marca.centro - v[i])
                assertTrue("$que ${marca.numero}: $dentro", dentro > lejos)
            }
        }
    }
}
