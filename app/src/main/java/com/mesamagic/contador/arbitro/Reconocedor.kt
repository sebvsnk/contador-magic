package com.mesamagic.contador.arbitro

/** Un nombre de carta encontrado en una frase, entre las palabras [desde] y [hasta]. La primera de [cartas] es la más probable. */
class Vista(val cartas: List<Int>, val desde: Int, val hasta: Int)

private val ENLACES = setOf("de", "del", "la", "el", "los", "las", "lo", "the", "of", "a", "al", "an", "y", "e", "and")

/** Detrás de estas, hasta una palabra corriente nombra una carta: «lanzo un Relámpago», «respondo con Contrahechizo». */
private val ANUNCIAN = setOf(
    "lanzo", "lanza", "lanzan", "lanzar", "lance", "juego", "juega", "juegan", "jugar", "tiro", "tira", "tirar", "hace", "llamada", "llama",
    "respondo", "responde", "responden", "responder",
)
/** Y delante de estas: «¿un Relámpago mata a…?». */
private val ACTUAN = setOf("mata", "destruye", "contrarresta", "exilia", "puede", "hace")
private val ARTICULOS = setOf("un", "una", "el", "la", "mi", "su", "tu")

private const val MAX_PALABRAS = 9
private const val PARECIDO = 0.8
private const val PARECIDO_UNA = 0.86
private const val SUENA = 0.6
private const val LARGO_UNA = 7
private const val DEMASIADO_VISTA = 400
private const val MAX_ALTERNATIVAS = 5
private const val MAX_CON = 12
private const val MAX_DUDOSAS = 3

/** Encuentra nombres de cartas en lo que se ha dicho, aunque el dictado los haya escrito mal o a medias. */
class Reconocedor(private val fichero: Fichero, private val lexico: Lexico) {
    /** [clave] es cómo suena, todo junto. [corto] si es solo lo de delante de la coma: «Vito». */
    private class Apodo(val carta: Int, val clave: String, val palabras: Int, val corriente: Boolean, val corto: Boolean)

    private val apodos: List<Apodo>
    private val porClave: Map<String, List<Apodo>>
    private val porPalabra: Map<String, List<Pair<Apodo, Int>>>
    private val deUna: Map<Char, List<Apodo>>

    init {
        val todos = ArrayList<Apodo>(fichero.entradas.size * 3)
        val sueltas = HashMap<String, MutableList<Pair<Apodo, Int>>>()
        fun apuntar(carta: Int, nombre: String, corriente: Boolean, corto: Boolean) {
            val palabras = trocear(nombre)
            val sonidos = sonidos(palabras).ifEmpty { return }
            val apodo = Apodo(carta, sonidos.joinToString(""), sonidos.size, corriente || esDelJuego(palabras), corto)
            todos += apodo
            if (!apodo.corriente && !corto && sonidos.size > 1) {
                sonidos.forEachIndexed { i, s -> if (s.length > 3) sueltas.getOrPut(s) { mutableListOf() } += apodo to i }
            }
        }
        fichero.entradas.forEachIndexed { i, entrada ->
            for (n in entrada.nombres) {
                apuntar(i, n.texto, n.corriente, corto = false)
                val delante = n.texto.substringBefore(',', "")
                if (delante.length > 3) apuntar(i, delante, trocear(delante).all { it in fichero.palabras }, corto = true)
            }
        }
        apodos = todos
        porClave = todos.groupBy { it.clave }
        porPalabra = sueltas.filterValues { it.size <= DEMASIADO_VISTA }
        deUna = todos.filter { it.palabras == 1 && !it.corriente && !it.corto && it.clave.length >= LARGO_UNA }.groupBy { it.clave[0] }
    }

    /** [palabras] viene de [trocear]. [cerca] son los nombres de las cartas que ya están en la mesa: ganan a las demás. */
    fun buscar(palabras: List<String>, cerca: Set<String> = emptySet()): List<Vista> {
        val utiles = palabras.indices.filter { palabras[it] !in ENLACES }
        val suenan = utiles.map { sonido(palabras[it]) }
        val libres = BooleanArray(utiles.size) { true }
        val vistas = mutableListOf<Vista>()

        fun apuntar(desde: Int, n: Int, quienes: List<Apodo>) {
            for (i in desde until desde + n) libres[i] = false
            val cartas = quienes.sortedWith(
                compareBy({ a -> fichero.entradas[a.carta].nombres.none { it.texto in cerca } }, { it.corto }, { fichero.entradas[it.carta].rango }),
            ).map { it.carta }.distinct().take(MAX_ALTERNATIVAS)
            vistas += Vista(cartas, utiles[desde], utiles[desde + n - 1])
        }

        /** Un nombre no empieza ni acaba en una palabra corriente, ni es solo vocabulario del juego. */
        fun nombrable(desde: Int, n: Int) = palabras[utiles[desde]] !in VACIAS && palabras[utiles[desde + n - 1]] !in VACIAS &&
            !esDelJuego(palabras.subList(utiles[desde], utiles[desde + n - 1] + 1))

        // Primero los que suenan igual, de más largo a más corto.
        for (n in minOf(MAX_PALABRAS, utiles.size) downTo 1) for (desde in 0..utiles.size - n) {
            if ((desde until desde + n).any { !libres[it] }) continue
            val suenaAsi = porClave[suenan.subList(desde, desde + n).joinToString("")] ?: continue
            val dichas = palabras.subList(utiles[desde], utiles[desde + n - 1] + 1)
            var antes = utiles[desde] - 1
            val articulo = palabras.getOrNull(antes) in ARTICULOS
            if (articulo) antes--
            val trasCarta = palabras.getOrNull(antes) == "carta"
            if (palabras.getOrNull(antes) == "con") antes--
            val anunciada = palabras.getOrNull(antes) in ANUNCIAN || articulo && palabras.getOrNull(utiles[desde + n - 1] + 1) in ACTUAN
            // «Relámpago mata a…», al empezar.
            val empieza = utiles[desde] == 0 && palabras.getOrNull(utiles[desde + n - 1] + 1) in ACTUAN
            val valen = suenaAsi.filter { a ->
                when {
                    trasCarta -> true
                    dichas.all { it in VACIAS } -> false
                    esDelJuego(dichas) -> !a.corto && anunciada && !articulo
                    a.corriente || dichas.all { it in fichero.palabras } && n == 1 -> !a.corto && (n == utiles.size || anunciada || empieza)
                    else -> true
                }
            }
            if (valen.isNotEmpty()) apuntar(desde, n, valen)
        }

        // Luego los que se parecen y comparten al menos una palabra poco vista.
        while (true) {
            var mejor: Triple<Int, Int, Apodo>? = null
            var cuanto = 0.0
            for (p in utiles.indices) if (libres[p]) for ((apodo, q) in porPalabra[suenan[p]].orEmpty()) {
                for (n in apodo.palabras - 1..apodo.palabras + 1) for (desde in p - q - 1..p - q + 1) {
                    if (n < 2 || desde < 0 || desde + n > utiles.size || p !in desde until desde + n) continue
                    if ((desde until desde + n).any { !libres[it] } || !nombrable(desde, n)) continue
                    val valor = parecido(suenan.subList(desde, desde + n).joinToString(""), apodo.clave, PARECIDO)
                    if (valor > cuanto || valor == cuanto && valor > 0 && gana(apodo, mejor!!.third)) {
                        cuanto = valor
                        mejor = Triple(desde, n, apodo)
                    }
                }
            }
            val (desde, n, apodo) = mejor ?: break
            apuntar(desde, n, listOf(apodo))
        }

        // Por último, los de una palabra larga, que el dictado puede haber partido en dos.
        for (n in 2 downTo 1) for (desde in 0..utiles.size - n) {
            if ((desde until desde + n).any { !libres[it] }) continue
            val dichas = palabras.subList(utiles[desde], utiles[desde + n - 1] + 1)
            if (dichas.any { it in fichero.palabras && it.length > 2 || it in VACIAS } || esDelJuego(dichas)) continue
            val clave = suenan.subList(desde, desde + n).joinToString("")
            if (clave.length < LARGO_UNA) continue
            val mejor = deUna[clave[0]].orEmpty().map { it to parecido(clave, it.clave, PARECIDO_UNA) }.filter { it.second > 0 }
                .maxWithOrNull(compareBy({ it.second }, { -fichero.entradas[it.first.carta].rango })) ?: continue
            apuntar(desde, n, listOf(mejor.first))
        }
        return vistas.sortedBy { it.desde }
    }

    /** Para una palabra que no se ha entendido, las cartas que la llevan en su nombre, si son pocas. */
    fun con(palabra: String): List<Int> =
        if (palabra.length < 4 || palabra in VACIAS || palabra in RELLENO || esDelJuego(listOf(palabra))) emptyList()
        else porPalabra[sonido(palabra)].orEmpty().map { it.first.carta }.distinct().takeIf { it.size <= MAX_CON }.orEmpty()
            .sortedBy { fichero.entradas[it].rango }.take(MAX_DUDOSAS)

    /** El trozo que el dictado no ha entendido: de la primera a la última palabra que no es corriente ni del juego. */
    fun raro(palabras: List<String>): IntRange? {
        val raras = palabras.indices.filter { i ->
            palabras[i].let { it.length > 2 && it !in ENLACES && it !in VACIAS && it !in RELLENO && it !in fichero.palabras && !esDelJuego(listOf(it)) }
        }
        return if (raras.isEmpty() || raras.last() - raras.first() >= MAX_PALABRAS) null else raras.first()..raras.last()
    }

    /** Las cartas que más se parecen a cómo suena todo eso junto, con el nombre que se parece: «blasfemasak» es Blasphemous Act. */
    fun suenanA(palabras: List<String>): List<Pair<Int, String>> {
        val clave = sonido(palabras.joinToString(""))
        if (clave.length < LARGO_UNA) return emptyList()
        return apodos.map { it to parecido(clave, sonido(it.clave), SUENA) }.filter { it.second > 0 }
            .sortedWith(compareBy({ -it.second }, { fichero.entradas[it.first.carta].rango })).map { it.first.carta }.distinct().take(MAX_DUDOSAS)
            .map { c -> c to fichero.entradas[c].nombres.maxBy { parecido(clave, sonido(trocear(it.texto).joinToString("")), 0.0) }.texto }
    }

    private fun gana(a: Apodo, b: Apodo) = fichero.entradas[a.carta].rango < fichero.entradas[b.carta].rango

    private fun esDelJuego(palabras: List<String>): Boolean = lexico.leer(palabras).let { it.sueltas.isEmpty() && it.conceptos.isNotEmpty() }

    private fun sonidos(palabras: List<String>) = palabras.filter { it !in ENLACES }.map(::sonido).filter { it.isNotEmpty() }
}
