package com.mesamagic.contador.dibujo

const val ALTO_PANEL = 368f
private const val ANCHO_MESA = 1280f
private const val Y_ABAJO = 432f
private const val HUECO = 4f

/**
 * Dónde va el panel de un jugador y cómo son sus bordes, visto desde su sitio: los de arriba se dibujan
 * girados. Las cuatro esquinas son distancias al borde izquierdo de la caja que lo contiene.
 */
data class Sitio(
    val jugador: Int,
    val x: Float,
    val y: Float,
    val ancho: Float,
    val abajo: Boolean,
    val arribaIzq: Float,
    val arribaDer: Float,
    val abajoDer: Float,
    val abajoIzq: Float,
    val jugadores: Int,
) {
    fun izquierda(y: Float): Float = arribaIzq + (abajoIzq - arribaIzq) * y / ALTO_PANEL
    fun derecha(y: Float): Float = arribaDer + (abajoDer - arribaDer) * y / ALTO_PANEL

    /** Centro del número, y frontera entre restar y sumar. */
    val medio: Float = (izquierda(138f) + derecha(138f)) / 2

    private val fichasDesde = maxOf(izquierda(226f), izquierda(352f)) + 11
    private val fichasHasta = minOf(derecha(226f), derecha(352f)) - 11
    val anchoFichas: Float = minOf(fichasHasta - fichasDesde, if (jugadores > 4) 362f else 440f)
    val xFichas: Float = (fichasDesde + fichasHasta - anchoFichas) / 2
}

/** El jugador 1 está abajo a la derecha y el orden sigue el sentido del reloj. */
fun sitios(n: Int): List<Sitio> {
    val filaAbajo = (n + 1) / 2
    return List(n) { i ->
        val abajo = i < filaAbajo
        val m = if (abajo) filaAbajo else n - filaAbajo
        val j = if (abajo) filaAbajo - 1 - i else i - filaAbajo
        // Las divisiones convergen hacia la barra central, como los plomos de una vidriera.
        fun fuera(q: Int) = if (m == 3) floatArrayOf(0f, 408f, 872f, ANCHO_MESA)[q] else ANCHO_MESA * q / m
        fun dentro(q: Int) = when (q) {
            0 -> 0f
            m -> ANCHO_MESA
            else -> ANCHO_MESA / 2 + (fuera(q) - ANCHO_MESA / 2) * 0.6f
        }
        val huecoIzq = if (j > 0) HUECO else 0f
        val huecoDer = if (j < m - 1) HUECO else 0f
        val dentroIzq = dentro(j) + huecoIzq
        val dentroDer = dentro(j + 1) - huecoDer
        val fueraIzq = fuera(j) + huecoIzq
        val fueraDer = fuera(j + 1) - huecoDer
        val x = minOf(dentroIzq, fueraIzq)
        val fin = maxOf(dentroDer, fueraDer)
        if (abajo) Sitio(i, x, Y_ABAJO, fin - x, true, dentroIzq - x, dentroDer - x, fueraDer - x, fueraIzq - x, n)
        else Sitio(i, x, 0f, fin - x, false, fin - dentroDer, fin - dentroIzq, fin - fueraIzq, fin - fueraDer, n)
    }
}
