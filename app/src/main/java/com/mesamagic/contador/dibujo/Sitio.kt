package com.mesamagic.contador.dibujo

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

const val ANCHO_MESA = 1280f
const val ALTO_MESA = 800f

/** Lo que separa dos paneles vecinos. */
private const val RENDIJA = 6f

/** Curva de las esquinas de los paneles. */
const val RADIO_PANEL = 26f

/**
 * Cómo se reparte la mesa: en dos filas enfrentadas, en dos que miran hacia abajo o, de [LADO], todos en una sola, de
 * izquierda a derecha. Con dos jugadores, así o cada uno en un extremo corto de la tablet.
 */
enum class Disposicion {
    FILAS, ABAJO, VERTICAL, LADO;

    /** Todos leen la mesa desde el mismo lado: la isla va arriba y nada se escribe del revés. */
    val unSentido get() = this == ABAJO || this == LADO
}

/** [vertical] es la elegida para dos jugadores; [haciaAbajo] y, si es que sí, [enUnaFila], para más. */
fun disposicion(jugadores: Int, vertical: Boolean, haciaAbajo: Boolean, enUnaFila: Boolean = false) = when {
    jugadores == 2 -> if (vertical) Disposicion.VERTICAL else Disposicion.LADO
    !haciaAbajo -> Disposicion.FILAS
    enUnaFila -> Disposicion.LADO
    else -> Disposicion.ABAJO
}

/** A la que se pasa al girar la mesa. Pulsando unas cuantas veces se vuelve a la primera. */
fun Disposicion.siguiente(jugadores: Int) = when (this) {
    Disposicion.FILAS -> Disposicion.ABAJO
    Disposicion.ABAJO, Disposicion.VERTICAL -> Disposicion.LADO
    Disposicion.LADO -> if (jugadores == 2) Disposicion.VERTICAL else Disposicion.FILAS
}

/** Un rectángulo, en unidades de la maqueta. */
data class Caja(val x: Float, val y: Float, val ancho: Float, val alto: Float) {
    val derecha get() = x + ancho
    val abajo get() = y + alto
}

/**
 * Alturas y tamaños de un panel, contando desde su borde de dentro. La ilustración lo llena entero; encima van las
 * vidas, la fila del nombre y, abajo, el muelle con los contadores.
 */
class Medidas(
    val alto: Float,
    /** Entre los bordes del panel y el vidrio. */
    val margen: Float,
    val altoMuelle: Float,
    val altoNombre: Float,
    hueco: Float,
    /** Hasta dónde llega lo que asoma por el borde de dentro, la isla o el micrófono. Con 0 no asoma nada. */
    val tope: Float,
    /** Letra de las vidas con dos cifras, y como mucho con más. */
    val cuerpo: Int,
    val cuerpoLargo: Int,
    val margenSigno: Float,
    /** Lo que ocupa la ilustración de arriba abajo, y dónde debe quedar la cara. */
    val altoArte: Float,
    val cara: Float,
    /** Las mesas de dos: hay sitio de sobra, y los signos van a la altura de las vidas. */
    val grande: Boolean = true,
    /** Altura del centro de las vidas. Sin ella, a mitad de camino entre [tope] y el nombre. */
    centroVidas: Float? = null,
    /** El alto está tan justo que las vidas se ajustan al hueco que les dejan los contadores, las hojas y los dados. */
    val justo: Boolean = false,
    /** Un panel alto y estrecho, de los de tres o más en una sola fila. */
    val enColumna: Boolean = false,
) {
    val yMuelle = alto - margen - altoMuelle
    val yNombre = yMuelle - hueco - altoNombre

    /** Alto de la zona que suma y resta. */
    val zona = yNombre - 4

    val yVidas = centroVidas ?: ((tope + zona) / 2)
    val ladoSigno = if (grande) 84f else 50f
    val ySigno = if (grande) yVidas - ladoSigno / 2 else zona - ladoSigno - 1

    val radio = if (grande) 28f else 24f
    val radioFicha = if (grande) 22f else 18f
    val anchoMaximo = if (grande) 772f else 616f
}

private val EN_FILAS = Medidas(397f, 9f, 72f, 46f, 6f, 34f, 262, 196, 12f, 397f, 40f, grande = false, centroVidas = 131f)

/**
 * Las dos filas que miran hacia abajo. La isla va arriba del todo, porque en el centro taparía los contadores de la
 * fila de arriba. Esa es más alta en lo que ocupa la isla, y así las vidas se ven igual de grandes en las dos.
 */
private val BAJO_LA_ISLA = Medidas(444f, 9f, 72f, 46f, 6f, 78f, 216, 190, 12f, 444f, 100f, grande = false, centroVidas = 195f, justo = true)
private val SIN_ISLA = Medidas(350f, 9f, 72f, 46f, 6f, 0f, 216, 190, 12f, 350f, 70f, grande = false, centroVidas = 101f, justo = true)
private val EN_VERTICAL = Medidas(637f, 14f, 92f, 56f, 9f, 44f, 490, 410, 26f, 637f, 110f)
private val DE_LADO = Medidas(ALTO_MESA, 14f, 92f, 56f, 9f, 78f, 430, 330, 16f, 640f, 130f)

/**
 * Tres o más en una sola fila. Lo que va debajo de las vidas lo coloca [Columna], según los contadores que haya. Cuanto
 * más estrechos, menos alta es la ilustración: si no, se vería una tira de ella.
 */
private fun enColumna(jugadores: Int) = Medidas(
    ALTO_MESA, 7f, 133f, 50f, 6f, 78f, 300, 300, 12f, altoArte = floatArrayOf(480f, 440f, 420f, 400f)[jugadores - 3], cara = 170f,
    grande = false, centroVidas = 270f, justo = true, enColumna = true,
)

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

    fun medio(y: Float): Float = (izquierda(y) + derecha(y)) / 2

    /** Centro del número, y frontera entre restar y sumar. */
    val medio: Float = medio(medidas.yVidas)

    /** Los paneles de una fila de dos, el doble de anchos que los de una de tres. */
    val amplio = !medidas.grande && ancho > 500

    /** El crédito de la ilustración va arriba, en el lado que queda lejos del micrófono. */
    val creditoALaDerecha = !medidas.enColumna && ancho < ANCHO_MESA / 2 && (x + ancho / 2 - ANCHO_MESA / 2).let { if (abajo) it > 1 else it < -1 }

    /** El que tiene el micrófono encima. */
    val centrado = !medidas.grande && medidas.tope > 0 && abs(x + ancho / 2 - ANCHO_MESA / 2) < 1

    /**
     * Lo más ancho que cabe a esa altura con su margen, centrado. Las esquinas del vidrio son redondas: los bordes se
     * miran un poco más adentro, a [arriba] de su borde de arriba y a [abajo] del de abajo.
     */
    fun tramo(y: Float, alto: Float, arriba: Float, abajo: Float, maximo: Float = medidas.anchoMaximo): Caja {
        val desde = izquierda(y + arriba, y + alto - abajo) + medidas.margen + 1
        val hasta = derecha(y + arriba, y + alto - abajo) - medidas.margen - 1
        val ancho = floor(minOf(hasta - desde, maximo))
        return Caja(round((desde + hasta - ancho) / 2), y, ancho, alto)
    }
}

/**
 * En filas, el jugador 1 está abajo a la derecha y el orden sigue el sentido del reloj. La mesa vertical ocupa un
 * lienzo de 800 × 1280; las demás, uno de 1280 × 800.
 */
fun sitios(n: Int, disposicion: Disposicion = Disposicion.FILAS): List<Sitio> = when (disposicion) {
    Disposicion.FILAS -> enFilas(n)
    Disposicion.ABAJO -> haciaAbajo(n)
    Disposicion.VERTICAL -> List(n) { recto(it, n, 0f, if (it == 0) 643f else 0f, 800f, abajo = it == 0, EN_VERTICAL) }
    Disposicion.LADO -> ((ANCHO_MESA - RENDIJA * (n - 1)) / n).let { ancho ->
        List(n) { recto(it, n, (ancho + RENDIJA) * it, 0f, ancho, abajo = true, if (n == 2) DE_LADO else enColumna(n)) }
    }
}

private fun recto(jugador: Int, jugadores: Int, x: Float, y: Float, ancho: Float, abajo: Boolean, medidas: Medidas) =
    Sitio(jugador, x, y, ancho, abajo, 0f, ancho, ancho, 0f, jugadores, medidas)

/** Cada uno en el mismo lugar que [enFilas]: al cambiar de una a otra, nadie busca su panel. */
private fun haciaAbajo(n: Int): List<Sitio> {
    val filaAbajo = (n + 1) / 2
    return List(n) { i ->
        val abajo = i < filaAbajo
        val m = if (abajo) filaAbajo else n - filaAbajo
        val j = if (abajo) filaAbajo - 1 - i else i - filaAbajo
        val ancho = (ANCHO_MESA - RENDIJA * (m - 1)) / m
        val medidas = if (abajo) SIN_ISLA else BAJO_LA_ISLA
        recto(i, n, j * (ancho + RENDIJA), if (abajo) ALTO_MESA - medidas.alto else 0f, ancho, abajo = true, medidas)
    }
}

private fun enFilas(n: Int): List<Sitio> {
    val filaAbajo = (n + 1) / 2
    return List(n) { i ->
        val abajo = i < filaAbajo
        val m = if (abajo) filaAbajo else n - filaAbajo
        val j = if (abajo) filaAbajo - 1 - i else i - filaAbajo
        // Las divisiones convergen hacia el centro, como los plomos de una vidriera.
        fun fuera(q: Int) = if (m == 3) floatArrayOf(0f, 408f, 872f, ANCHO_MESA)[q] else ANCHO_MESA * q / m
        fun dentro(q: Int) = when (q) {
            0 -> 0f
            m -> ANCHO_MESA
            else -> ANCHO_MESA / 2 + (fuera(q) - ANCHO_MESA / 2) * 0.6f
        }
        val huecoIzq = if (j > 0) RENDIJA / 2 else 0f
        val huecoDer = if (j < m - 1) RENDIJA / 2 else 0f
        val dentroIzq = dentro(j) + huecoIzq
        val dentroDer = dentro(j + 1) - huecoDer
        val fueraIzq = fuera(j) + huecoIzq
        val fueraDer = fuera(j + 1) - huecoDer
        val x = minOf(dentroIzq, fueraIzq)
        val fin = maxOf(dentroDer, fueraDer)
        if (abajo) {
            Sitio(i, x, ALTO_MESA - EN_FILAS.alto, fin - x, true, dentroIzq - x, dentroDer - x, fueraDer - x, fueraIzq - x, n, EN_FILAS)
        } else {
            Sitio(i, x, 0f, fin - x, false, fin - dentroDer, fin - dentroIzq, fin - fueraIzq, fin - fueraDer, n, EN_FILAS)
        }
    }
}

/**
 * El hueco de la isla en la mesa, sin girar. Con [dados] es más larga: lleva todo lo que se puede lanzar. Si es [corta]
 * solo caben tres botones de 48 a cada lado del micrófono.
 */
fun isla(disposicion: Disposicion, dados: Boolean, corta: Boolean = false): Caja {
    val vertical = disposicion == Disposicion.VERTICAL
    val ancho = when {
        !dados -> if (corta) 428f else 726f
        vertical -> 780f
        else -> 1040f
    }
    val alto = if (dados && vertical) 108f else 60f
    val (x, y) = centro(disposicion)
    return Caja(x - ancho / 2, y - alto / 2, ancho, alto)
}

const val LADO_MICROFONO = 104f

fun microfono(disposicion: Disposicion): Caja {
    val (x, y) = centro(disposicion)
    val arriba = if (disposicion.unSentido) 6f else y - LADO_MICROFONO / 2
    return Caja(x - LADO_MICROFONO / 2, arriba, LADO_MICROFONO, LADO_MICROFONO)
}

private fun centro(disposicion: Disposicion) = when (disposicion) {
    Disposicion.FILAS -> ANCHO_MESA / 2 to ALTO_MESA / 2
    Disposicion.VERTICAL -> ALTO_MESA / 2 to ANCHO_MESA / 2
    Disposicion.LADO, Disposicion.ABAJO -> ANCHO_MESA / 2 to 42f
}
