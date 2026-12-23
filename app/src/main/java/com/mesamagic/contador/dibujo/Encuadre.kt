package com.mesamagic.contador.dibujo

/** Dónde se supone la cara, contando desde arriba: la app no sabe dónde está en cada ilustración. */
private const val CARA = 0.2f

/** Lo que sobresale como poco en los paneles pequeños, sumando los dos lados. */
private const val SOBRA = 20f

/** Dónde va una ilustración, en unidades del panel. */
class Encuadre(val x: Float, val y: Float, val ancho: Float, val alto: Float)

/** Cubre el panel sin deformar una ilustración de [ancho] × [alto], con la cara a la altura de las vidas. */
fun encuadre(s: Sitio, ancho: Int, alto: Int): Encuadre {
    val forma = ancho.toFloat() / alto
    val m = s.medidas
    val anchoFinal = maxOf(maxOf(s.medio, s.ancho - s.medio) * 2 + if (m.grande) 0f else SOBRA, m.altoArte * forma)
    val altoFinal = anchoFinal / forma
    val y = (m.cara - CARA * altoFinal).coerceAtMost(0f).coerceAtLeast(m.altoArte - altoFinal)
    return Encuadre(s.medio - anchoFinal / 2, y, anchoFinal, altoFinal)
}
