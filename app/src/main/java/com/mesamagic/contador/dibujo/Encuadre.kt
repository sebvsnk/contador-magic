package com.mesamagic.contador.dibujo

import kotlin.math.abs

/** Dónde se supone la cara, contando desde arriba: la app no sabe dónde está en cada ilustración. */
private const val CARA = 0.2f

/** Dónde va una ilustración, con el origen arriba, en el centro del número. */
class Encuadre(val x: Float, val y: Float, val ancho: Float, val alto: Float)

/** Cubre el cristal entero sin deformar una ilustración de [ancho] × [alto]. */
fun encuadre(s: Sitio, ancho: Int, alto: Int): Encuadre {
    val forma = ancho.toFloat() / alto
    val m = s.medidas
    val anchoFinal = maxOf(maxOf(s.medio, s.ancho - s.medio) * 2 + m.sobra, m.cristal * forma)
    val altoFinal = anchoFinal / forma
    val centro = s.x + if (s.abajo) s.medio else s.ancho - s.medio
    // El rosetón de la barra tapa el principio de los paneles que tiene justo encima o debajo.
    val cara = if (abs(centro - ANCHO_MESA / 2) < 1) m.caraBajoRoseton else m.cara
    val y = (cara - CARA * altoFinal).coerceAtMost(0f).coerceAtLeast(m.cristal - altoFinal)
    return Encuadre(-anchoFinal / 2, y, anchoFinal, altoFinal)
}
