package com.mesamagic.contador.dibujo

import kotlin.math.floor
import kotlin.math.round

/** Lo mínimo que mide de ancho una casilla para acertar con el dedo, y las filas que se procura no pasar. */
private const val CASILLA_MINIMA = 43f
private const val FILAS_COMODAS = 3
private const val ALTO_CASILLA = 60f

private const val ALTO_NOMBRE = 50f
private const val LADO_MARCA = 46f
private const val ENTRE_FILAS = 6f

/** El hueco de las vidas: debajo del micrófono y de lo que se acaba de sumar, y encima de los signos. */
private const val TECHO = 142f
private const val SUELO = 340f
private const val Y_SIGNO = 350f
private const val LADO_SIGNO = 64f

/** El sitio de la mesa donde se para el dado, y sale su resultado. */
private const val DADO_DESDE = 530f
private const val DADO_HASTA = 750f

/** Lo que las cifras más altas suben de más, a este tamaño: el panel las dibuja algo por encima de su sitio. */
private const val ASOMA = 6f

/** Con menos ancho que este, las hojas van en varias filas. */
private const val ANCHO_DE_TIRA = 400f

/**
 * En un panel alto y estrecho, de los de tres o más jugadores en una sola fila. Sobra alto y falta ancho: el muelle
 * crece hacia arriba, fila a fila, y caben en él todos los contadores. Las vidas y los signos no se mueven de su sitio.
 */
class Columna(
    override val sitio: Sitio,
    elegidos: Int,
    private val marcas: Int,
    conDano: Boolean,
    conImpuesto: Boolean,
    editando: Boolean,
) : Reparto {
    private val margen = sitio.medidas.margen + 1
    private val ancho = floor(sitio.ancho - 2 * margen)
    private val izquierda = round((sitio.ancho - ancho) / 2)
    private val pie = sitio.medidas.alto - sitio.medidas.margen

    override val relleno = 5f
    override val hueco = 3f
    override val enMuelle = elegidos
    override val enNombre = 0
    override val enCinta = 0
    override val apilado = ancho < ANCHO_DE_TIRA

    private val rivales = if (conDano) sitio.jugadores - 1 else 0
    private val piezas = rivales + (if (conImpuesto) 1 else 0) + elegidos

    /** Con los tres puntos. */
    private fun filas(porFila: Int) = piezas / porFila + 1

    /** Las casillas más anchas que no pasen de tres filas. Con muchos contadores en un panel muy estrecho, cuatro. */
    private val porFila: Int = run {
        val maximo = floor((ancho - 2 * relleno + hueco) / (CASILLA_MINIMA + hueco)).toInt()
        val minimo = if (sitio.jugadores == 3) 4 else 3
        (minimo..maximo).firstOrNull { filas(it) <= FILAS_COMODAS } ?: maximo
    }
    private val paso = (ancho - 2 * relleno + hueco) / porFila
    private val casilla = paso - hueco

    override val muelle: Caja = run {
        val filas = filas(porFila)
        val alto = filas * (ALTO_CASILLA + hueco) - hueco + 2 * relleno
        // Sin casillas de daño, solo tan ancho como lo que lleva.
        val suyo = if (rivales > 0 || filas > 1) ancho else 2 * relleno + (piezas + 1) * paso - hueco
        Caja(izquierda + (ancho - suyo) / 2, pie - alto, suyo, alto)
    }

    private fun y(fila: Int) = muelle.y + relleno + fila * (ALTO_CASILLA + hueco)

    override val puntos: Caja = run {
        // Solos en su fila, la llenan.
        val solos = piezas > 0 && piezas % porFila == 0
        val suyo = if (solos) muelle.ancho - 2 * relleno else casilla
        Caja(muelle.derecha - relleno - suyo, y(piezas / porFila), suyo, ALTO_CASILLA)
    }

    override val casillas: List<Caja> = List(piezas) { k ->
        val fila = k / porFila
        val enFila = minOf(porFila, piezas - fila * porFila)
        val largo = enFila * paso - hueco
        val centrada = muelle.x + (muelle.ancho - largo) / 2
        val x = if (enFila == porFila) centrada else minOf(centrada, puntos.x - hueco - largo)
        Caja(x + k % porFila * paso, y(fila), casilla, ALTO_CASILLA)
    }

    override val nombre: Caja = run {
        val debajo = if (editando) minOf(muelle.y, hoja(Hoja.EDITOR).y) else muelle.y
        Caja(izquierda, debajo - ENTRE_FILAS - ALTO_NOMBRE, ancho, ALTO_NOMBRE)
    }

    /** Encima del nombre: a su lado no le dejarían sitio. */
    override fun marca(k: Int): Caja {
        val largo = marcas * (LADO_MARCA + ENTRE_FILAS) - ENTRE_FILAS
        val x = (sitio.ancho - largo) / 2 + k * (LADO_MARCA + ENTRE_FILAS)
        return Caja(x, nombre.y - ENTRE_FILAS - LADO_MARCA, LADO_MARCA, LADO_MARCA)
    }

    override val menos = Caja(sitio.medidas.margenSigno, Y_SIGNO, LADO_SIGNO, LADO_SIGNO)
    override val mas = menos.copy(x = sitio.ancho - sitio.medidas.margenSigno - LADO_SIGNO)

    override fun burbuja(k: Int): Caja = error("Todos los contadores van en el muelle")
    override fun cinta(k: Int): Caja = error("Todos los contadores van en el muelle")
    override fun cintaALaVista(dados: Boolean) = false

    override val columnas = when {
        !apilado -> 5
        sitio.jugadores == 6 -> 2
        else -> 8 - sitio.jugadores
    }

    override fun hoja(hoja: Hoja, opciones: Int): Caja {
        val alto = when (hoja) {
            Hoja.EDITOR -> if (apilado) 133f else 72f
            Hoja.MENU -> (opciones / columnas + 1).let { 12 + it * (if (columnas == 2) 52f else 60f) + (it - 1) * hueco }
            Hoja.MANA -> if (apilado) 264f else 146f
            Hoja.CADA_RIVAL -> if (apilado) 226f else 146f
        }
        return Caja(izquierda, pie - alto, ancho, alto)
    }

    override fun zona(tapa: Caja?): Float =
        if (tapa != null) tapa.y - ENTRE_FILAS else (if (marcas > 0) marca(0).y else nombre.y) - 4

    /** Las cifras de todos acaban a la misma altura. Ninguna hoja llega hasta ellas. */
    override fun numero(vida: String, tapa: Caja?, dados: Boolean): Numero {
        val bajoElDado = dados && sitio.x < DADO_HASTA && sitio.x + sitio.ancho > DADO_DESDE
        val alto = SUELO - if (bajoElDado) BAJO_EL_DADO + ASOMA else TECHO
        val cuerpo = minOf((alto / (SUBE + BAJA)).toInt(), ((ancho - 4) / ancho(vida)).toInt())
        return Numero(SUELO - BAJA * cuerpo, cuerpo)
    }
}
