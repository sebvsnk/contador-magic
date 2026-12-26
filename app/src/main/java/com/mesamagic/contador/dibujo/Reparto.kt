package com.mesamagic.contador.dibujo

import kotlin.math.floor
import kotlin.math.round
import kotlin.math.roundToInt

/** Lo que se abre encima del muelle. Todas menos el [EDITOR] tapan también la fila del nombre y los signos. */
enum class Hoja { EDITOR, MENU, MANA, CADA_RIVAL }

/** Dónde se escriben las vidas: la altura de su centro y el tamaño de la letra. */
data class Numero(val y: Float, val cuerpo: Int)

/** Dónde va cada cosa en un panel. */
interface Reparto {
    val sitio: Sitio

    /** Entre el borde del muelle y sus casillas, y entre una casilla y otra. */
    val relleno: Float
    val hueco: Float
    val muelle: Caja

    /** Las del muelle, por orden: el daño de cada rival, el impuesto y los [enMuelle] contadores elegidos que caben. */
    val casillas: List<Caja>
    val puntos: Caja
    val enMuelle: Int

    /** Los elegidos que no caben en el muelle van junto al nombre y, si aún quedan, en una cinta entre − y +. */
    val enNombre: Int
    val enCinta: Int
    val nombre: Caja
    fun burbuja(k: Int): Caja
    fun cinta(k: Int): Caja
    fun cintaALaVista(dados: Boolean): Boolean

    /** El monarca y la iniciativa. */
    fun marca(k: Int): Caja
    val menos: Caja
    val mas: Caja

    /** Columnas del menú de los tres puntos. */
    val columnas: Int

    /** Las hojas son demasiado estrechas para ponerlo todo seguido: va en varias filas. */
    val apilado: Boolean

    /** Dónde se abre [hoja]. En la del menú caben [opciones] y «Cerrar». */
    fun hoja(hoja: Hoja, opciones: Int = 0): Caja

    /** Alto de la zona que suma y resta, por encima de lo que haya abierto. */
    fun zona(tapa: Caja?): Float

    /** [tapa] es la hoja que cubre el nombre, y [dados], si el resultado de una tirada asoma en el centro de la mesa. */
    fun numero(vida: String, tapa: Caja?, dados: Boolean): Numero
}

/** Con [editando] hay abierta una hoja de las que dejan el nombre a la vista. */
fun Reparto(
    sitio: Sitio,
    elegidos: Int,
    marcas: Int = 0,
    conDano: Boolean = true,
    conImpuesto: Boolean = true,
    editando: Boolean = false,
): Reparto =
    if (sitio.medidas.enColumna) Columna(sitio, elegidos, marcas, conDano, conImpuesto, editando)
    else Franjas(sitio, elegidos, marcas, conDano, conImpuesto)

/** Entre las burbujas de la fila del nombre. */
private const val HUECO_NOMBRE = 6f
private const val HUECO_CINTA = 4f

/** Lo que suben y bajan las cifras de Grenze desde el centro de su línea, en proporción a su tamaño. */
const val SUBE = 0.265f
const val BAJA = 0.395f

/** Hasta dónde llega el resultado de un dado cuando la isla está arriba. */
const val BAJO_EL_DADO = 228f

/** Lo que mide de ancho cada carácter de Grenze, en proporción a su tamaño. */
fun ancho(vida: String) = vida.sumOf { if (it.isDigit()) 0.504 else 0.606 }

/** En los paneles anchos. El muelle es de una sola fila, y lo que no cabe se reparte por encima. */
class Franjas(
    override val sitio: Sitio,
    elegidos: Int,
    private val marcas: Int = 0,
    conDano: Boolean = true,
    conImpuesto: Boolean = true,
) : Reparto {
    private val m = sitio.medidas
    private val estrecho = !m.grande && !sitio.amplio
    private val rivales = if (conDano) sitio.jugadores - 1 else 0
    private val fijas = if (conImpuesto) 1 else 0

    override val relleno = if (estrecho) 5f else 6f
    override val hueco = if (estrecho) 3f else 4f
    val anchoFicha = if (m.grande) (if (elegidos > 8) 58f else 72f) else if (sitio.amplio) 60f else 45f
    val anchoMenu = if (m.grande) 72f else if (sitio.amplio) 60f else 44f

    private val tramo = sitio.tramo(m.yMuelle, m.altoMuelle, 16f, 24f - m.margen)
    private val paso = anchoFicha + hueco
    private val libre = tramo.ancho - 2 * relleno - anchoMenu - if (rivales > 0) SEPARACION + hueco else 0f

    /** Los que caben dejando a los rivales su ancho mínimo. */
    override val enMuelle: Int = run {
        val minimo = if (m.grande) 124f else if (sitio.amplio) 62f else 44f
        floor((libre - rivales * (minimo + hueco) - fijas * paso) / paso).toInt().coerceIn(0, elegidos)
    }

    /** Ancho de cada casilla de daño de comandante. Fuera de las mesas de dos se guarda sitio para un contador. */
    val anchoRival: Float = if (rivales == 0) 0f else {
        val fichas = fijas + if (m.grande) enMuelle else maxOf(enMuelle, 1)
        val maximo = if (m.grande) 170f else if (sitio.amplio) 84f else 50f
        minOf(maximo, floor((libre - fichas * paso) / rivales - hueco))
    }

    /** Sin casillas de daño, solo tan ancho como lo que lleva. */
    override val muelle: Caja = if (rivales > 0) tramo else {
        val ancho = 2 * relleno + (fijas + enMuelle) * paso + anchoMenu
        tramo.copy(x = tramo.x + round((tramo.ancho - ancho) / 2), ancho = ancho)
    }

    /**
     * Lo que ocupan el daño de los rivales, el impuesto y los contadores que caben: en el centro del muelle, haya los que
     * haya. Si ahí no caben, tan a la derecha como dejan los tres puntos, que no se mueven.
     */
    val contadores: Caja = run {
        val fichas = fijas + enMuelle
        val piezas = if (rivales > 0) rivales + 1 + fichas else fichas
        val ancho = rivales * anchoRival + (if (rivales > 0) SEPARACION else 0f) + fichas * anchoFicha + maxOf(0, piezas - 1) * hueco
        val tope = muelle.derecha - relleno - anchoMenu - hueco - ancho
        val x = minOf(muelle.x + (muelle.ancho - ancho) / 2, tope).coerceAtLeast(muelle.x + relleno)
        Caja(x, muelle.y + relleno, ancho, muelle.alto - 2 * relleno)
    }

    override val casillas: List<Caja> = run {
        var x = contadores.x
        List(rivales + fijas + enMuelle) { k ->
            if (rivales > 0 && k == rivales) x += SEPARACION + hueco
            contadores.copy(x = x, ancho = if (k < rivales) anchoRival else anchoFicha).also { x += it.ancho + hueco }
        }
    }
    override val puntos = contadores.copy(x = muelle.derecha - relleno - anchoMenu, ancho = anchoMenu)

    override val enNombre: Int = (elegidos - enMuelle).let { minOf(it, if (m.grande) 4 else maxOf(2, it - 5)) }
    override val enCinta: Int = elegidos - enMuelle - enNombre

    private val fila = sitio.tramo(m.yNombre, m.altoNombre, 12f, 0f)
    private val anchoBurbuja = if (m.grande) 84f else 58f
    private val ladoMarca = m.altoNombre

    override val nombre: Caja = fila.copy(
        ancho = fila.ancho - enNombre * (anchoBurbuja + HUECO_NOMBRE) - marcas * (ladoMarca + HUECO_NOMBRE),
    )

    override fun burbuja(k: Int) =
        fila.copy(x = nombre.derecha + HUECO_NOMBRE + k * (anchoBurbuja + HUECO_NOMBRE), ancho = anchoBurbuja)

    /** Al final de la fila. */
    override fun marca(k: Int) =
        fila.copy(x = fila.derecha - (marcas - k) * (ladoMarca + HUECO_NOMBRE) + HUECO_NOMBRE, ancho = ladoMarca)

    private val signos = m.ySigno to m.ySigno + m.ladoSigno
    override val menos = Caja(sitio.izquierda(signos.first, signos.second) + m.margenSigno, m.ySigno, m.ladoSigno, m.ladoSigno)
    override val mas = menos.copy(x = sitio.derecha(signos.first, signos.second) - m.margenSigno - m.ladoSigno)

    private val desdeCinta = menos.derecha + HUECO_NOMBRE
    private val hastaCinta = mas.x - HUECO_NOMBRE
    private val anchoCinta = if (enCinta == 0) 0f else
        minOf(58f, floor((hastaCinta - desdeCinta + HUECO_CINTA) / enCinta) - HUECO_CINTA)

    override fun cinta(k: Int): Caja {
        val total = enCinta * (anchoCinta + HUECO_CINTA) - HUECO_CINTA
        val x = round((desdeCinta + hastaCinta - total) / 2)
        return Caja(x + k * (anchoCinta + HUECO_CINTA), m.ySigno, anchoCinta, 46f)
    }

    /** Con todos hacia abajo, al del centro el dado le deja tan poco alto que las vidas ocupan también el de la cinta. */
    override fun cintaALaVista(dados: Boolean) = !(m.justo && sitio.centrado && dados)

    override val apilado = false
    override val columnas = if (estrecho) 5 else 7
    private fun filas(opciones: Int) = opciones / columnas + 1

    override fun hoja(hoja: Hoja, opciones: Int): Caja {
        val alto = when (hoja) {
            Hoja.EDITOR -> m.altoMuelle
            Hoja.MENU -> filas(opciones).let { 12 + it * (if (m.grande) 72f else 60f) + (it - 1) * hueco }
            Hoja.MANA, Hoja.CADA_RIVAL -> if (m.grande) 158f else 146f
        }
        val maximo = when (hoja) {
            Hoja.EDITOR -> 440f
            Hoja.CADA_RIVAL -> 470f
            Hoja.MANA -> if (m.grande) 700f else m.anchoMaximo
            Hoja.MENU -> m.anchoMaximo
        }
        return sitio.tramo(m.alto - m.margen - alto, alto, 22f, 24f - m.margen, maximo)
    }

    override fun zona(tapa: Caja?): Float = if (tapa == null) m.zona else tapa.y - 6

    override fun numero(vida: String, tapa: Caja?, dados: Boolean): Numero {
        if (m.justo) return ajustado(vida, tapa, dados)
        val largo = vida.length > 2
        val dos = { corto: Int, mucho: Int -> if (largo) mucho else corto }
        val base = when {
            m.grande -> {
                val centro = (m.tope + zona(tapa)) / 2
                if (dados && m.alto < ALTO_MESA) Numero(centro + 18, dos(430, 390))
                else Numero(centro, dos(m.cuerpo, m.cuerpoLargo))
            }
            tapa != null -> if (tapa.alto > 150) Numero(120f, dos(170, 140)) else Numero(122f, dos(190, 160))
            dados && sitio.centrado -> if (enCinta > 0) Numero(161f, dos(148, 136)) else Numero(172f, dos(180, 156))
            enCinta > 0 -> Numero(121f, dos(236, 178))
            else -> Numero(m.yVidas, dos(m.cuerpo, m.cuerpoLargo))
        }
        // En las mesas de dos los signos están a los lados del número; en las demás, por debajo.
        val cabe = if (m.grande) mas.x - menos.derecha - 4 else sitio.derecha(base.y) - sitio.izquierda(base.y) - 20
        return base.copy(cuerpo = minOf(base.cuerpo, (cabe / ancho(vida)).toInt()))
    }

    /** Las cifras más grandes que caben entre lo que hay encima y lo que hay debajo, y entre los dos signos. */
    private fun ajustado(vida: String, tapa: Caja?, dados: Boolean): Numero {
        val bajoElDado = dados && sitio.centrado && (tapa == null || tapa.y > BAJO_EL_DADO + 50)
        val techo = if (bajoElDado) BAJO_EL_DADO else m.yVidas - SUBE * m.cuerpo
        val suelo = when {
            tapa != null -> tapa.y - 8
            bajoElDado -> m.zona - 2
            enCinta > 0 -> m.ySigno - 2
            else -> m.yVidas + BAJA * m.cuerpo
        }
        val maximo = if (vida.length > 2) m.cuerpoLargo else m.cuerpo
        val cabe = (mas.x - menos.derecha - 4) / ancho(vida)
        val cuerpo = minOf(maximo, ((suelo - techo) / (SUBE + BAJA)).roundToInt(), cabe.toInt())
        return Numero((techo + suelo + (SUBE - BAJA) * cuerpo) / 2, cuerpo)
    }

    companion object {
        /** Entre el daño de comandante y el resto de fichas, además del hueco. */
        const val SEPARACION = 2f
    }
}
