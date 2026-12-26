package com.mesamagic.contador.dibujo

import kotlin.math.hypot

/** Lo que manda cada vidriera antes de que llegue la siguiente, y lo que tarda la siguiente en taparla. */
const val TURNO_MS = 9000
const val RELEVO_MS = 1800

private const val VUELTA_MS = 100_000
private const val SE_ACERCA = 0.4f

/** Cómo se ve una de las vidrieras de la portada en un momento. */
class Toma(val vidriera: Int, val alfa: Float, val escala: Float)

/** Los grados que ha girado el rosetón. Giran todas a la vez: al relevarse, parece que la misma rueda cambia de cristales. */
fun giro(ms: Long): Float = 360f * (ms % VUELTA_MS) / VUELTA_MS

/** Lo que se ve a los [ms] de abrirse la portada, de abajo arriba. Mientras llega una, la anterior se sigue acercando. */
fun tomas(ms: Long, cuantas: Int): List<Toma> {
    val turno = ms / TURNO_MS
    val edad = ms % TURNO_MS
    fun toma(turno: Long, edad: Long, alfa: Float) =
        Toma((turno % cuantas).toInt(), alfa, 1 + SE_ACERCA * edad / (TURNO_MS + RELEVO_MS))
    val llega = toma(turno, edad, (edad.toFloat() / RELEVO_MS).coerceAtMost(1f))
    return if (turno > 0 && llega.alfa < 1f) listOf(toma(turno - 1, edad + TURNO_MS, 1f), llega) else listOf(llega)
}

/** El lado de un cuadrado que tapa una pantalla de [ancho] × [alto] por mucho que gire. */
fun ladoDelRoseton(ancho: Float, alto: Float): Float = hypot(ancho, alto)
