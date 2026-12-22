package com.mesamagic.contador.dibujo

import kotlin.math.abs

/** Alto del cristal, que es la zona que suma y resta; debajo va la repisa, con los contadores y el nombre. */
const val ALTO_CRISTAL = 212f

/** Dónde se supone la cara, contando desde arriba: la app no sabe dónde está en cada ilustración. */
private const val CARA = 0.2f

/** El rosetón de la barra tapa el principio de los paneles que tiene justo encima o debajo. */
private const val CARA_LIBRE = 42f
private const val CARA_BAJO_ROSETON = 62f

/** Dónde va una ilustración, con el origen arriba, en el centro del número. */
class Encuadre(val x: Float, val y: Float, val ancho: Float, val alto: Float)

/** Cubre el cristal entero sin deformar una ilustración de [ancho] × [alto]. */
fun encuadre(s: Sitio, ancho: Int, alto: Int): Encuadre {
    val forma = ancho.toFloat() / alto
    val anchoFinal = maxOf(maxOf(s.medio, s.ancho - s.medio) * 2 + 40, ALTO_CRISTAL * forma)
    val altoFinal = anchoFinal / forma
    val centro = s.x + if (s.abajo) s.medio else s.ancho - s.medio
    val cara = if (abs(centro - ANCHO_MESA / 2) < 1) CARA_BAJO_ROSETON else CARA_LIBRE
    val y = (cara - CARA * altoFinal).coerceAtMost(0f).coerceAtLeast(ALTO_CRISTAL - altoFinal)
    return Encuadre(-anchoFinal / 2, y, anchoFinal, altoFinal)
}
