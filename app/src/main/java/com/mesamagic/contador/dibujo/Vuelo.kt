package com.mesamagic.contador.dibujo

import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val VUELTA = 2 * PI.toFloat()

/** Un momento del vuelo: el centro en la mesa, cuánto se ha levantado y cómo está girado. */
class Pose(val x: Float, val y: Float, val alto: Float, val giro: Giro)

/** Lo que tarda cada bote, en parte del vuelo, y lo que sube. En el primero ya viene cayendo. */
private class Bote(val desde: Float, val hasta: Float, val alto: Float)

private val BOTES = listOf(Bote(0.3f, 0.58f, 0.42f), Bote(0.58f, 0.76f, 0.15f), Bote(0.76f, 0.86f, 0.04f))
private const val CAIDA = 0.3f

private fun altura(t: Float): Float {
    if (t < CAIDA) return 0.9f * (1 - (t / CAIDA).pow(2))
    val bote = BOTES.firstOrNull { t < it.hasta } ?: return 0f
    val u = (t - bote.desde) / (bote.hasta - bote.desde)
    return bote.alto * 4 * u * (1 - u)
}

private fun frenando(t: Float) = 1 - (1 - t).pow(1.9f)

/**
 * Un dado que entra en [desde], rueda hacia donde avanza y se para en [hasta] con el giro [parado]. Va de 0 a 1, y
 * lo que hace por el camino cambia en cada tirada con [azar].
 */
fun rueda(desde: Pair<Float, Float>, hasta: Pair<Float, Float>, parado: Giro, azar: Random): (Float) -> Pose {
    val (dx, dy) = hasta.first - desde.first to hasta.second - desde.second
    val largo = hypot(dx, dy)
    // En la mesa, y crece hacia abajo; en el dado, hacia arriba.
    val rodar = Vec(dy, dx, 0f)
    val vueltas = (2.3f + azar.nextFloat() * 0.5f) * (largo / 577).coerceIn(0.8f, 1.4f) * VUELTA
    val lado = azar.nextFloat() - 0.5f
    val torcer = Vec(0.3f * lado, 0.4f, 1f)
    val torcido = (1.6f + azar.nextFloat() * 1.6f) * if (lado < 0) -1 else 1
    val curva = lado * 190
    return { t ->
        val s = frenando(t.coerceIn(0f, 1f))
        val falta = 1 - s
        val desvio = sin(s * PI.toFloat()) * curva / largo
        Pose(
            desde.first + dx * s - dy * desvio,
            desde.second + dy * s + dx * desvio,
            altura(t),
            if (falta <= 0f) parado else giro(rodar, -falta * vueltas) * giro(torcer, falta * torcido) * parado,
        )
    }
}

/** Una moneda que salta en [centro], da vueltas en el aire y cae con el giro [parado]. */
fun salto(centro: Pair<Float, Float>, parado: Giro): (Float) -> Pose = { t ->
    val falta = 1 - frenando(t.coerceIn(0f, 1f))
    val giro = if (falta <= 0f) parado else giro(Vec(1f, 0.12f, 0f), -falta * 4 * VUELTA) * parado
    Pose(centro.first, centro.second, 1.25f * 4 * t * (1 - t), giro)
}
