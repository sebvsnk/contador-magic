package com.mesamagic.contador.dibujo

const val ANCHO_MESA = 1280f
private const val HUECO = 4f

/**
 * Cómo se reparte la mesa: en dos filas enfrentadas o, con dos jugadores, cada uno en un extremo corto de la
 * tablet o los dos del mismo lado, de izquierda a derecha.
 */
enum class Disposicion { FILAS, VERTICAL, LADO }

fun disposicion(jugadores: Int, vertical: Boolean) = when {
    jugadores != 2 -> Disposicion.FILAS
    vertical -> Disposicion.VERTICAL
    else -> Disposicion.LADO
}

/**
 * Alturas y tamaños de un panel, contando desde su borde junto a la barra. Primero va el [cristal], que es la
 * zona que suma y resta; después, la repisa con los contadores y el nombre.
 */
class Medidas(
    val alto: Float,
    val cristal: Float,
    /** Letra de las vidas con dos cifras, y como mucho con más. */
    val cuerpo: Int,
    val cuerpoLargo: Int,
    val margenSigno: Float,
    val margenFichas: Float,
    /** Las mesas de dos: hay sitio de sobra, y las vidas van en el centro del cristal. */
    val grande: Boolean = true,
) {
    val ladoSigno = if (grande) 72 else 52
    val ySigno = if (grande) cristal / 2 - 36 else 112f

    /** Lo más lejos del centro que puede llegar un signo. */
    val alcanceSigno = if (grande) 640f else 290f

    /** Dónde debe quedar la cara de una ilustración, con el rosetón encima o sin él. */
    val cara = if (grande) 140f else 42f
    val caraBajoRoseton = if (grande) 140f else 62f

    /** Lo que la ilustración sobresale como poco, sumando los dos lados. */
    val sobra = if (grande) 0f else 40f

    val altoFicha = if (grande) 86 else 74
    val huecoFichas = if (grande) 6 else 3
    val yNombre = cristal + if (grande) 104 else 92

    /** Cuántos contadores se ven sobre la ilustración cuando no caben en su fila. */
    val sobreElCristal = if (grande) 4 else 2

    /** Borde de arriba de la caja del número, de 144 de alto. Con ilustración baja un poco, para no tapar la cara. */
    fun yNumero(cuerpo: Int, conArte: Boolean): Float =
        if (grande) cristal / 2 - 72 - 0.065f * cuerpo else (if (conArte) 138 else 130) - 0.372f * cuerpo

    /** En las mesas de dos va debajo del número: encima taparía la cara. */
    fun yAviso(cuerpo: Int): Float = if (grande) cristal / 2 + 0.32f * cuerpo + 18 else 47f
}

private val EN_FILAS = Medidas(368f, 212f, 214, 150, 10f, 11f, grande = false)
private val EN_VERTICAL = Medidas(592f, 428f, 268, 268, 40f, 24f)
private val DE_LADO = Medidas(736f, 572f, 300, 300, 28f, 20f)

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
    val medidas: Medidas,
) {
    fun izquierda(y: Float): Float = arribaIzq + (abajoIzq - arribaIzq) * y / medidas.alto
    fun derecha(y: Float): Float = arribaDer + (abajoDer - arribaDer) * y / medidas.alto

    /** Hasta dónde se puede dibujar entre dos alturas sin pisar los bordes inclinados. */
    fun izquierda(de: Float, a: Float): Float = maxOf(izquierda(de), izquierda(a))
    fun derecha(de: Float, a: Float): Float = minOf(derecha(de), derecha(a))

    /** Centro del número, y frontera entre restar y sumar. */
    val medio: Float = (izquierda(138f) + derecha(138f)) / 2

    private val fichasDesde = izquierda(medidas.cristal + 14, medidas.alto - 16) + medidas.margenFichas
    private val fichasHasta = derecha(medidas.cristal + 14, medidas.alto - 16) - medidas.margenFichas
    val anchoFichas: Float =
        (fichasHasta - fichasDesde).coerceAtMost(if (medidas.grande) ANCHO_MESA else if (jugadores > 4) 362f else 440f)
    val xFichas: Float = (fichasDesde + fichasHasta - anchoFichas) / 2
    val anchoFicha = if (medidas.grande) 66 else if (jugadores > 4) 46 else 58

    /** Ancho de cada casilla de daño de comandante. */
    val anchoRival = when {
        medidas.grande -> 178
        jugadores > 5 -> 40
        else -> maxOf(50, (175 - 3 * (jugadores - 2)) / (jugadores - 1))
    }

    /** Cuántos contadores elegidos caben en la fila, junto a los que están siempre y los tres puntos. */
    fun caben(conDano: Boolean, conImpuesto: Boolean): Int {
        val dano = if (conDano) (anchoRival + 3) * (jugadores - 1) - 3 + HUECO_DANO else 0
        val fichas = (anchoFichas - dano + medidas.huecoFichas) / (anchoFicha + medidas.huecoFichas)
        return fichas.toInt() - if (conImpuesto) 2 else 1
    }

    companion object {
        /** Entre el daño de comandante y el resto de fichas. */
        const val HUECO_DANO = 6
    }
}

/**
 * En filas, el jugador 1 está abajo a la derecha y el orden sigue el sentido del reloj. La mesa vertical ocupa un
 * lienzo de 800 × 1280; las demás, uno de 1280 × 800.
 */
fun sitios(n: Int, disposicion: Disposicion = Disposicion.FILAS): List<Sitio> = when (disposicion) {
    Disposicion.FILAS -> enFilas(n)
    Disposicion.VERTICAL -> List(n) { recto(it, 0f, if (it == 0) 688f else 0f, 800f, abajo = it == 0, EN_VERTICAL) }
    Disposicion.LADO -> List(n) { recto(it, 642f * it, 64f, 638f, abajo = true, DE_LADO) }
}

private fun recto(jugador: Int, x: Float, y: Float, ancho: Float, abajo: Boolean, medidas: Medidas) =
    Sitio(jugador, x, y, ancho, abajo, 0f, ancho, ancho, 0f, jugadores = 2, medidas)

private fun enFilas(n: Int): List<Sitio> {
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
        if (abajo) {
            Sitio(i, x, 432f, fin - x, true, dentroIzq - x, dentroDer - x, fueraDer - x, fueraIzq - x, n, EN_FILAS)
        } else {
            Sitio(i, x, 0f, fin - x, false, fin - dentroDer, fin - dentroIzq, fin - fueraIzq, fin - fueraDer, n, EN_FILAS)
        }
    }
}
