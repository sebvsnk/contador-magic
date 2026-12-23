package com.mesamagic.contador.arbitro

enum class Nivel {
    /** Escrita y revisada de antemano. */
    REVISADA,

    /** Sacada del texto de las cartas. */
    CARTAS,

    /** No hay respuesta segura: solo lo que puede ayudar. */
    NADA,
}

/** Una carta reconocida. [otras] son las que también podrían ser. */
class Mencion(val carta: Carta, val otras: List<Int>)

class Respuesta(
    val pregunta: String,
    val nivel: Nivel,
    val titular: String,
    /** Lo que se ha entendido, aparte de las cartas. */
    val ideas: List<String>,
    val cartas: List<Mencion> = emptyList(),
    /** La pregunta preparada a la que contesta. */
    val contesta: String? = null,
    val pasos: List<String> = emptyList(),
    val nota: String? = null,
    val ejemplo: Reparto? = null,
    /** Aclaraciones oficiales de las cartas, en inglés. */
    val aclaraciones: List<String> = emptyList(),
    val citas: List<Cita> = emptyList(),
    val parecidas: List<Encontrada> = emptyList(),
) {
    /** Alguna regla de las que cita ha cambiado desde que se revisó. */
    val porRevisar get() = citas.any { it.ahora == null }
}

/** Las cartas descargadas y cómo reconocerlas. */
class Baraja(val fichero: Fichero, lexico: Lexico) {
    val reconocedor = Reconocedor(fichero, lexico)
}

/** Contesta preguntas sin inteligencia artificial: con las respuestas preparadas, el texto de las cartas y el reglamento. */
class Arbitro(archivo: (String) -> String) {
    val lexico = Lexico(archivo("lexico.txt"))
    private val respuestas = Respuestas(archivo("respuestas.txt"), lexico)
    private val combinaciones = bloques(archivo("combinaciones.txt")).map { (id, porTipo) ->
        Combinacion(porTipo.getValue('c').single().split(" + ").map { it.split('/').toSet() }, preparada(id, porTipo))
    }
    private val huellas = archivo("huellas.txt").lines().filter { ' ' in it }.associate { it.substringBefore(' ') to it.substringAfter(' ') }

    @Volatile var reglas: Reglas? = null
    @Volatile var baraja: Baraja? = null

    private class Combinacion(val cartas: List<Set<String>>, val preparada: Preparada)

    /**
     * [cerca] son los nombres de las cartas que ya están en la mesa. [cambios] corrige lo que se entendió mal: a qué
     * carta corresponde cada una de las nombradas, por orden, o nulo si no era una carta.
     */
    fun responder(pregunta: String, cerca: Set<String> = emptySet(), cambios: Map<Int, Int?> = emptyMap()): Respuesta {
        val palabras = trocear(pregunta)
        val baraja = baraja
        val vistas = baraja?.reconocedor?.buscar(palabras, cerca).orEmpty().mapIndexedNotNull { i, v ->
            if (i in cambios) cambios[i]?.let { nueva -> Vista(listOf(nueva) + (v.cartas - nueva), v.desde, v.hasta) } else v
        }
        val menciones = vistas.map { v -> Mencion(baraja!!.fichero.carta(v.cartas.first()), v.cartas.drop(1)) }
        val sinCartas = palabras.filterIndexed { i, _ -> vistas.none { i in it.desde..it.hasta } }
        val leido = lexico.leer(sinCartas)
        val ideas = leido.conceptos.map { it.nombre }.distinct()
        val cartas = menciones.map { it.carta }.distinct()

        combinacion(cartas, leido)?.let { return revisada(pregunta, it, ideas, menciones, contesta = null) }
        val hallazgo = respuestas.buscar(leido)
        if (cartas.isNotEmpty()) {
            var anterior = 0
            val nombradas = vistas.mapIndexed { i, v -> Nombrada(menciones[i].carta, palabras.subList(anterior, v.desde)).also { anterior = v.hasta + 1 } }
            comprobar(leido, nombradas)?.let { c ->
                return Respuesta(
                    pregunta, Nivel.CARTAS, c.titular, ideas, menciones, pasos = c.pasos, aclaraciones = aclaraciones(cartas, leido),
                    citas = c.citas.map(::alDia), parecidas = listOfNotNull(hallazgo.segura) + hallazgo.parecidas,
                )
            }
        }
        // Con dos cartas, lo que se pregunta suele depender de ellas: la regla general solo se ofrece.
        val segura = hallazgo.segura?.takeIf { cartas.size < 2 }
        if (segura != null) {
            return revisada(pregunta, segura.preparada, ideas, menciones, segura.pregunta, hallazgo.parecidas, if (cartas.isEmpty()) null else GENERAL)
        }
        val solaCarta = cartas.isNotEmpty() && leido.conceptos.all { it.id in DE_SIEMPRE } && leido.sueltas.size <= 1
        val parecidas = (listOfNotNull(hallazgo.segura) + hallazgo.parecidas).take(3)
        return Respuesta(
            pregunta,
            if (solaCarta) Nivel.CARTAS else Nivel.NADA,
            if (solaCarta) "Esto es lo que dice" + (if (cartas.size == 1) " ${cartas[0].nombre}." else "n las cartas.") else NO_LO_SE,
            ideas, menciones,
            aclaraciones = aclaraciones(cartas, leido),
            citas = if (solaCarta) emptyList() else cercanas(leido, cartas),
            parecidas = if (solaCarta) emptyList() else parecidas,
        )
    }

    /** La respuesta que se ha elegido entre las parecidas. */
    fun elegir(anterior: Respuesta, cual: Encontrada): Respuesta =
        revisada(anterior.pregunta, cual.preparada, anterior.ideas, anterior.cartas, cual.pregunta, nota = if (anterior.cartas.isEmpty()) null else GENERAL)

    /** El texto oficial de una regla, en inglés. */
    fun regla(cita: Cita): String? = cita.ahora?.let { reglas?.texto(it) }

    /** Lo que sale al buscar a mano en el reglamento, en español o en inglés. */
    fun buscarEnReglas(texto: String): List<Cita> {
        val reglas = reglas ?: return emptyList()
        texto.trim().lowercase().takeIf { NUMERO.matches(it) }?.let { n -> return reglas.desde(n, MAX_BUSCADAS).map { Cita(it, reglas.titulo(it)) } }
        val leido = lexico.leer(trocear(texto))
        return reglas.buscar((leido.conceptos.map { it.ingles } + leido.sueltas).joinToString(" "), MAX_BUSCADAS)
            .mapNotNull { t -> t.numero?.let { Cita(it, t.titulo) } }
    }

    private fun combinacion(cartas: List<Carta>, leido: Leido): Preparada? {
        val nombres = cartas.map { it.cara.nombre }
        val ideas = leido.conceptos.mapTo(HashSet()) { it.id }
        return combinaciones.firstOrNull { c ->
            nombres.size == c.cartas.size && c.preparada.temas.all { grupo -> grupo.any { it in ideas } } &&
                (nombres.zip(c.cartas).all { (n, cuales) -> n in cuales } || nombres.reversed().zip(c.cartas).all { (n, cuales) -> n in cuales })
        }?.preparada
    }

    private fun revisada(
        pregunta: String, r: Preparada, ideas: List<String>, cartas: List<Mencion>, contesta: String?,
        parecidas: List<Encontrada> = emptyList(), nota: String? = null,
    ) = Respuesta(
        pregunta, Nivel.REVISADA, r.titular, ideas, cartas, contesta, r.pasos, listOfNotNull(r.nota, nota).joinToString("\n").ifEmpty { null },
        r.ejemplo, citas = r.citas.map(::alDia), parecidas = parecidas,
    )

    /** Busca el número actual de una regla que se revisó con otra edición. Sin reglamento, vale el que tenía. */
    private fun alDia(cita: Cita): Cita {
        val reglas = reglas ?: return cita
        val huella = huellas[cita.numero] ?: return cita
        return cita.copy(ahora = reglas.conHuella(huella, cita.numero))
    }

    private fun cercanas(leido: Leido, cartas: List<Carta>): List<Cita> {
        val consulta = leido.conceptos.sortedByDescending { it.fuerte }.map { it.ingles }.ifEmpty { cartas.flatMap { it.cara.propias } }
        return reglas?.buscar(consulta.joinToString(" "), 6).orEmpty().mapNotNull { t -> t.numero?.let { Cita(it, t.titulo) } }.distinctBy { it.titulo }.take(3)
    }

    /** Las que nombran a otra de las cartas o hablan de lo que se pregunta. */
    private fun aclaraciones(cartas: List<Carta>, leido: Leido): List<String> {
        val buscadas = leido.conceptos.filter { it.id !in DE_SIEMPRE }.flatMap { Reglas.palabras(it.ingles) }.toSet()
        return cartas.flatMap { carta ->
            val otras = cartas.filter { it !== carta }.map { it.cara.nombre }
            carta.aclaraciones.map { a -> a to Reglas.palabras(a).toSet().let { p -> (p intersect buscadas).size + if (otras.any { it in a }) 10 else 0 } }
        }.filter { it.second >= 2 }.sortedByDescending { it.second }.take(2).map { it.first }
    }

    private companion object {
        const val NO_LO_SE = "No tengo una respuesta preparada para esto."
        const val GENERAL = "Es la regla general. Si la carta dice otra cosa, manda la carta."
        const val MAX_BUSCADAS = 20
        val NUMERO = Regex("\\d{3}(\\.\\d*[a-z]?)?")
        val DE_SIEMPRE = setOf("criatura", "hechizo", "lanzar", "campo", "turno", "permanente")
    }
}
