package com.mesamagic.contador.dibujo

import com.mesamagic.contador.juego.Azar
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Un punto o una dirección en el espacio: x a la derecha, y hacia arriba y z hacia quien mira. */
data class Vec(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec) = Vec(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec) = Vec(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Float) = Vec(x * k, y * k, z * k)
    fun punto(o: Vec) = x * o.x + y * o.y + z * o.z
    fun cruz(o: Vec) = Vec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    val largo get() = sqrt(punto(this))
    fun unitario() = this * (1 / largo)
}

/** Un giro, por sus filas. */
data class Giro(val a: Vec, val b: Vec, val c: Vec) {
    operator fun times(v: Vec) = Vec(a.punto(v), b.punto(v), c.punto(v))

    /** Primero [o] y después este. */
    operator fun times(o: Giro): Giro {
        fun fila(f: Vec) = o.a * f.x + o.b * f.y + o.c * f.z
        return Giro(fila(a), fila(b), fila(c))
    }
}

/** El giro de [angulo] radianes alrededor de [eje]. */
fun giro(eje: Vec, angulo: Float): Giro {
    val (x, y, z) = eje.unitario()
    val c = cos(angulo)
    val s = sin(angulo)
    val d = 1 - c
    return Giro(
        Vec(c + x * x * d, x * y * d - z * s, x * z * d + y * s),
        Vec(y * x * d + z * s, c + y * y * d, y * z * d - x * s),
        Vec(z * x * d - y * s, z * y * d + x * s, c + z * z * d),
    )
}

/** Un número escrito en una cara: dónde, hacia qué lado tiene la cabeza y el cuerpo de su letra. */
class Marca(val numero: Int, val centro: Vec, val arriba: Vec, val cuerpo: Float)

class CaraDado(val normal: Vec, val vertices: List<Vec>, val centro: Vec, val marcas: List<Marca>)

/** Un dado de radio 1, sin girar. [talla] iguala lo grandes que se ven unos y otros. */
class Cuerpo(val caras: List<CaraDado>, val talla: Float, private val parados: Map<Int, Giro>) {
    /** Cómo queda cuando sale [numero]: derecho y un poco de lado, para que se note el volumen. */
    fun parado(numero: Int): Giro = parados.getValue(numero)
}

private val CUERPOS = (Azar.entries - Azar.MONEDA - Azar.JUGADOR).associateWith { lazy(LazyThreadSafetyMode.NONE) { construir(it) } }

fun cuerpo(que: Azar): Cuerpo = CUERPOS.getValue(que).value

private const val PHI = 1.6180340f
private const val CASI = 1e-3f
private val SIGNOS = listOf(1f, -1f)

/** Las tres vueltas de cada punto: x, y, z; z, x, y; y, z, x. */
private fun List<Vec>.vueltas() = flatMap { (x, y, z) -> listOf(Vec(x, y, z), Vec(z, x, y), Vec(y, z, x)) }
private fun signos(punto: (Float, Float) -> Vec) = SIGNOS.flatMap { a -> SIGNOS.map { b -> punto(a, b) } }
private val CUBO = SIGNOS.flatMap { z -> signos { a, b -> Vec(a, b, z) } }

private fun vertices(que: Azar): List<Vec> = when (que) {
    Azar.D4 -> listOf(Vec(1f, 1f, 1f), Vec(1f, -1f, -1f), Vec(-1f, 1f, -1f), Vec(-1f, -1f, 1f))
    Azar.D6 -> CUBO
    Azar.D8 -> SIGNOS.map { Vec(it, 0f, 0f) }.vueltas()
    Azar.D10 -> {
        // Diez puntos en zigzag y dos puntas. Con esta altura, los cuatro vértices de cada cara están en un plano.
        val punta = 1.05f
        val c = cos(PI.toFloat() / 5)
        val zigzag = punta * (1 - c) / (1 + c)
        List(10) { val g = it * PI.toFloat() / 5; Vec(cos(g), sin(g), if (it % 2 == 0) zigzag else -zigzag) } +
            SIGNOS.map { Vec(0f, 0f, it * punta) }
    }
    Azar.D12 -> CUBO + signos { a, b -> Vec(0f, a / PHI, b * PHI) }.vueltas()
    Azar.D20 -> signos { a, b -> Vec(0f, a, b * PHI) }.vueltas()
    Azar.MONEDA, Azar.JUGADOR -> error("$que no es un dado")
}

private fun List<Vec>.medio() = reduce(Vec::plus) * (1f / size)

/** Cada plano que deja todos los demás vértices a un lado es una cara. */
private fun planos(v: List<Vec>): List<Pair<Vec, List<Vec>>> {
    val caras = mutableListOf<Pair<Vec, List<Vec>>>()
    for (i in v.indices) for (j in i + 1..v.lastIndex) for (k in j + 1..v.lastIndex) {
        val recta = (v[j] - v[i]).cruz(v[k] - v[i])
        if (recta.largo < CASI) continue
        val n = recta.unitario().let { if (it.punto(v[i]) < 0) it * -1f else it }
        val lejos = n.punto(v[i])
        if (v.any { n.punto(it) > lejos + CASI } || caras.any { it.first.punto(n) > 1 - CASI }) continue
        val suyos = v.filter { n.punto(it) > lejos - CASI }
        val centro = suyos.medio()
        val x = (suyos[0] - centro).unitario()
        val y = n.cruz(x)
        caras += n to suyos.sortedBy { atan2((it - centro).punto(y), (it - centro).punto(x)) }
    }
    return caras
}

/** Las caras opuestas suman siempre lo mismo, como en un dado de verdad. */
private fun numerar(normales: List<Vec>): List<Int> {
    val total = normales.size
    val numeros = IntArray(total)
    var pareja = 0
    for (i in normales.indices) if (numeros[i] == 0) {
        val n = if (pareja % 2 == 0) pareja + 1 else total - pareja
        numeros[i] = n
        numeros[normales.indexOfFirst { it.punto(normales[i]) < CASI - 1 }] = total + 1 - n
        pareja++
    }
    return numeros.toList()
}

private fun construir(que: Azar): Cuerpo {
    val brutos = vertices(que)
    val radio = brutos.maxOf { it.largo }
    val puntos = brutos.map { it * (1 / radio) }
    val planos = planos(puntos)
    // El de 4 no tiene cara de arriba: el número está en las puntas, y se lee en las tres caras que se ven.
    if (que == Azar.D4) {
        val caras = planos.map { (n, v) ->
            val c = v.medio()
            CaraDado(n, v, c, v.map { Marca(puntos.indexOf(it) + 1, c + (it - c) * 0.42f, (it - c).unitario(), 0.46f) })
        }
        return Cuerpo(caras, 1.16f, puntos.indices.associate { i ->
            val z = puntos[i].unitario()
            val otro = puntos[(i + 1) % 4]
            i + 1 to giro(EJE_X, -0.12f) * mirando(z, (otro - z * z.punto(otro)).unitario())
        })
    }
    val numeros = numerar(planos.map { it.first })
    val letra = LETRA.getValue(que)
    val caras = planos.mapIndexed { i, (n, v) ->
        val c = v.medio()
        val cabeza = when (que) {
            Azar.D6 -> (v[0] + v[1]) * 0.5f
            Azar.D10 -> v.maxBy { it.z * it.z }
            else -> v[0]
        }
        val hueco = v.indices.minOf { ((v[it] + v[(it + 1) % v.size]) * 0.5f - c).largo }
        CaraDado(n, v, c, listOf(Marca(numeros[i], c, (cabeza - c).unitario(), hueco * letra)))
    }
    // El cubo se ladea más: de frente es un cuadrado.
    val ladeado = if (que == Azar.D6) giro(EJE_X, -0.3f) * giro(EJE_Y, -0.2f) else giro(EJE_X, -0.17f) * giro(EJE_Y, -0.09f)
    return Cuerpo(caras, TALLA.getValue(que), caras.associate { it.marcas[0].numero to ladeado * mirando(it.normal, it.marcas[0].arriba) })
}

val EJE_X = Vec(1f, 0f, 0f)
val EJE_Y = Vec(0f, 1f, 0f)
val EJE_Z = Vec(0f, 0f, 1f)

/** El giro que pone [frente] hacia quien mira, con [arriba] hacia arriba. */
private fun mirando(frente: Vec, arriba: Vec) = Giro(arriba.cruz(frente), arriba, frente)

private val LETRA = mapOf(Azar.D6 to 1.35f, Azar.D8 to 1.2f, Azar.D10 to 1.05f, Azar.D12 to 1.2f, Azar.D20 to 1.12f)
private val TALLA = mapOf(Azar.D6 to 1.04f, Azar.D8 to 1.06f, Azar.D10 to 1.02f, Azar.D12 to 0.98f, Azar.D20 to 1f)
