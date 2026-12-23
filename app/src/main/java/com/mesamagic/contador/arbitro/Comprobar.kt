package com.mesamagic.contador.arbitro

/** Lo que se saca del texto de las cartas. */
class Conclusion(val titular: String, val pasos: List<String>, val citas: List<Cita>)

/** Una carta nombrada en la pregunta y las palabras que lleva delante, desde la carta anterior. */
class Nombrada(val carta: Carta, val antes: List<String>)

/**
 * Contesta las preguntas que se resuelven leyendo el texto inglés de las cartas. [leido] es la pregunta sin los nombres.
 * Nulo si no es una de ellas o si el texto tiene algo que no se entiende.
 */
fun comprobar(leido: Leido, nombradas: List<Nombrada>): Conclusion? {
    val ideas = leido.conceptos.mapTo(HashSet()) { it.id }
    val cartas = nombradas.map { it.carta }.distinct()
    val sola = cartas.singleOrNull()
    val cuenta = when {
        "contrarrestar" in ideas || "no-contrarrestar" in ideas -> CUENTAN_CONTRA
        ideas.any { it in DEL_MAZO } -> DEL_MAZO
        else -> CUENTAN
    }
    // Algo que cambia la respuesta y que aquí no se tiene en cuenta: «con antimaleficio», si la carta no lo lleva.
    if (leido.conceptos.any { c -> c.fuerte && c.id !in cuenta && cartas.none { it.cara.tiene(c.ingles.substringBefore(' ')) } }) return null
    return when {
        sola != null && "ser-comandante" in ideas -> mandar(sola)
        "legal" in ideas && sola != null -> legalidad(sola)
        cartas.size == 2 && ("mazo" in ideas || "identidad" in ideas) -> cabeEnElMazo(cartas)
        sola != null && "identidad" in ideas -> identidad(sola)
        sola != null && "valor-mana" in ideas -> valorDeMana(sola)
        "contrarrestar" in ideas || "no-contrarrestar" in ideas ->
            if (ideas.any { it in DE_HABILIDAD } || pagaUnaHabilidad(leido, nombradas)) contrarrestarHabilidad(cartas)
            else if ("pagar-vida" in ideas) null
            else contrarrestar(nombradas, cartas)
        cartas.size == 2 && "bloquear" in ideas -> bloquear(nombradas)
        cartas.size == 2 && ideas.any { it in QUITAN } -> quitar(nombradas, ideas, conCifras = leido.sueltas.any { it.all(Char::isDigit) })
        sola != null && ("mareo" in ideas || "enseguida" in ideas) && ("atacar" in ideas || ideas.size == 1) -> atacarYa(sola)
        sola != null && "lanzar" in ideas && ideas.any { it in A_DESTIEMPO } -> lanzarAhora(sola)
        sola != null && ideas == setOf("objetivo") -> haceObjetivo(sola)
        else -> null
    }
}

private val DEL_MAZO = setOf("legal", "ser-comandante", "comandante", "mazo", "identidad", "valor-mana")
private val CUENTAN_CONTRA = setOf(
    "contrarrestar", "no-contrarrestar", "responder", "pila", "resolver", "objetivo", "instantaneo", "conjuro", "comandante", "planeswalker",
    "disparar", "activada", "pagar-vida",
)
private val CUENTAN = setOf(
    "destruir", "morir", "exiliar", "objetivo", "rebotar", "responder", "pila", "resolver", "instantaneo", "conjuro", "comandante",
    "turno-ajeno", "combate", "mareo", "planeswalker",
)
private val DE_HABILIDAD = setOf("habilidad", "activar", "disparar", "activada")
private val QUITAN = setOf("destruir", "matar", "morir", "exiliar", "objetivo", "rebotar")
private val A_DESTIEMPO = setOf("turno-ajeno", "responder", "combate", "instantaneo")
private val NO_PUEDE = Cita("101.2", "«No puede» manda")

private fun mandar(carta: Carta): Conclusion {
    val n = carta.nombre
    val cita = Cita("903.3", "Qué es un comandante")
    return when {
        "commander" in carta.prohibida -> Conclusion("No. $n está prohibida en Commander.", emptyList(), listOf(cita))
        carta.puedeMandar -> Conclusion("Sí. $n puede ser comandante.", listOf("Tu mazo llevaría ${colores(carta.identidad)}."), listOf(cita, Cita("903.4", "Identidad de color")))
        else -> Conclusion(
            "No. $n no puede ser comandante.",
            listOf("Tiene que ser una criatura, un vehículo o una nave espacial, y legendaria, o decir en su texto que puede serlo."),
            listOf(cita),
        )
    }
}

private fun legalidad(carta: Carta) = Conclusion(
    when {
        "commander" in carta.prohibida -> "No. ${carta.nombre} está prohibida en Commander."
        "commander" in carta.legal -> "Sí. ${carta.nombre} se puede jugar en Commander."
        else -> "No. ${carta.nombre} no es legal en Commander."
    },
    FORMATOS_ES.map { (id, nombre) -> "$nombre: " + if (id in carta.prohibida) "prohibida." else if (id in carta.legal) "legal." else "no entra." },
    listOf(Cita("903.5", "Cómo es un mazo de Commander")),
)

private val FORMATOS_ES = mapOf("standard" to "Estándar", "modern" to "Modern", "pauper" to "Pauper")

private fun identidad(carta: Carta) = Conclusion(
    "La identidad de color de ${carta.nombre}: ${colores(carta.identidad)}.",
    listOf("Cuentan los símbolos de maná de su coste y de su texto, también los de la otra cara."),
    listOf(Cita("903.4", "Identidad de color")),
)

private fun cabeEnElMazo(cartas: List<Carta>): Conclusion? {
    val manda = cartas.singleOrNull { it.puedeMandar } ?: return null
    val otra = cartas.first { it != manda }
    val sobran = otra.identidad.filter { it !in manda.identidad }
    val cita = listOf(Cita("903.5c", "Qué cabe en el mazo"), Cita("903.4", "Identidad de color"))
    return when {
        "commander" in otra.prohibida -> Conclusion("No. ${otra.nombre} está prohibida en Commander.", emptyList(), cita)
        "commander" !in otra.legal -> Conclusion("No. ${otra.nombre} no es legal en Commander.", emptyList(), cita)
        sobran.isEmpty() -> Conclusion("Sí. ${otra.nombre} cabe en un mazo de ${manda.nombre}.", identidades(otra, manda), cita)
        else -> Conclusion("No. ${otra.nombre} no cabe en un mazo de ${manda.nombre}.", identidades(otra, manda) + "Le sobra: ${colores(sobran)}.", cita)
    }
}

private fun identidades(vararg cartas: Carta) = cartas.map { "Identidad de ${it.nombre}: ${colores(it.identidad)}." }

private fun colores(letras: String): String {
    val nombres = letras.map { mapOf('W' to "blanco", 'U' to "azul", 'B' to "negro", 'R' to "rojo", 'G' to "verde").getValue(it) }
    return when (nombres.size) {
        0 -> "incoloro"
        1 -> nombres[0]
        else -> nombres.dropLast(1).joinToString(", ") + " y " + nombres.last()
    }
}

private fun valorDeMana(carta: Carta): Conclusion? {
    if ('X' in carta.cara.coste) return null
    return Conclusion(
        "El valor de maná de ${carta.nombre} es ${numero(carta.cara.valorMana)}.",
        listOf("No cambia por lo que pagues al lanzarla."),
        listOf(Cita("202.3", "Valor de maná")),
    )
}

private val CONTRARRESTA = Regex("[Cc]ounter target ([^.\\n]+?)(?: unless its controller pays (\\{[^ ]+\\}))?[.\\n]")

private fun contrarrestar(nombradas: List<Nombrada>, cartas: List<Carta>): Conclusion? {
    val (quien, cual) = when (cartas.size) {
        1 -> null to cartas[0]
        2 -> papeles(nombradas, VERBOS_CONTRA) { CONTRARRESTA.containsMatchIn(it.cara.sinParentesis) } ?: return null
        else -> return null
    }
    val n = cual.nombre
    val cara = cual.cara
    val base = Cita("701.6a", "Contrarrestar")
    if (cara.es("land")) {
        return Conclusion("No. $n es una tierra y no se puede contrarrestar.", listOf("Las tierras se juegan, no se lanzan: nunca son un hechizo."), listOf(Cita("305.1", "Jugar tierras"), base))
    }
    val inmune = Regex("(?i)(this spell|${Regex.escape(cara.nombre)}) can't be countered").containsMatchIn(cara.sinParentesis)
    if (!inmune && "can't be countered" in cara.sinParentesis) return null
    if (quien == null) {
        // Si la única nombrada es el contrahechizo, falta saber qué se quiere contrarrestar.
        if (CONTRARRESTA.containsMatchIn(cara.sinParentesis)) return null
        return if (inmune) {
            Conclusion("No. $n no se puede contrarrestar.", listOf("Lo dice su texto. Un contrahechizo la puede hacer objetivo, pero no la contrarresta."), listOf(NO_PUEDE, base))
        } else {
            Conclusion("Sí. $n se puede contrarrestar mientras está en la pila.", listOf("Hay que responder antes de que se resuelva.", "Una vez resuelta, ya es tarde."), listOf(base, Cita("117.4", "Cuándo se resuelve")))
        }
    }
    val dichos = CONTRARRESTA.findAll(quien.cara.sinParentesis + "\n").toList()
    val hechizo = dichos.singleOrNull() ?: return null
    val frase = hechizo.groupValues[1]
    if ("spell" !in frase) return null
    val solo = frase.substringBefore(", activated ability")
    val pago = hechizo.groupValues[2]
    return when (val encaje = encaja(solo, cara) ?: return null) {
        is Encaje.No -> Conclusion("No. ${quien.nombre} no puede contrarrestar $n.", listOf("No la puede hacer objetivo, porque ${encaje.porque}."), listOf(base, Cita("115.1", "Objetivos")))
        is Encaje.Segun -> if (inmune) null else Conclusion("Depende: ${quien.nombre} contrarresta $n si ${encaje.condicion}.", emptyList(), listOf(base))
        Encaje.Si -> if (inmune) {
            Conclusion(
                "No. $n no se puede contrarrestar.",
                listOf("${quien.nombre} la puede hacer objetivo.", "Al resolverse no la contrarresta: lo que «no puede» pasar gana a lo que sí.", "Lo demás que diga ${quien.nombre} sí ocurre."),
                listOf(NO_PUEDE, base),
            )
        } else if (pago.isNotEmpty()) {
            Conclusion("Sí, si quien lanzó $n no paga $pago.", listOf("Decide si paga cuando se resuelve ${quien.nombre}."), listOf(base, Cita("118.12a", "«A menos que pague»")))
        } else {
            Conclusion("Sí. ${quien.nombre} contrarresta $n.", listOf("Hay que lanzarla mientras $n está en la pila."), listOf(base, Cita("117.4", "Cuándo se resuelve")))
        }
    }
}

/** «Pago 50 vidas con X»: si el coste está en una habilidad activada de X, lo que se quiere contrarrestar es esa habilidad. */
private fun pagaUnaHabilidad(leido: Leido, nombradas: List<Nombrada>): Boolean {
    if (leido.conceptos.none { it.id == "pagar-vida" }) return false
    val dichas = nombradas.flatMap { it.antes }
    return nombradas.any { n -> PAGA_VIDAS.findAll(n.carta.cara.sinParentesis).any { it.groupValues[1] in dichas } }
}

private val PAGA_VIDAS = Regex("(?i)pay (\\d+) life[^.\\n]*:")

private fun contrarrestarHabilidad(cartas: List<Carta>): Conclusion? {
    val quien = cartas.singleOrNull { CONTRARRESTA.containsMatchIn(it.cara.sinParentesis + "\n") } ?: return null
    val frases = CONTRARRESTA.findAll(quien.cara.sinParentesis + "\n").map { it.groupValues[1] }.toList()
    val citas = listOf(Cita("701.6a", "Contrarrestar"), Cita("113.3b", "Habilidades activadas"), Cita("113.3c", "Habilidades disparadas"))
    val todas = frases.any { it == "activated or triggered ability" || it == "spell, activated ability, or triggered ability" }
    return when {
        todas -> Conclusion("Sí. ${quien.nombre} puede contrarrestar habilidades.", listOf("Valen las activadas y las disparadas.", "Las de maná no: no pasan por la pila."), citas)
        frases.none { "ability" in it } -> Conclusion("No. ${quien.nombre} solo contrarresta hechizos.", listOf("Una habilidad no es un hechizo, aunque salga de una carta."), citas)
        else -> null
    }
}

private fun bloquear(nombradas: List<Nombrada>): Conclusion? {
    val (bloquea, ataca) = papeles(nombradas, setOf("bloque")) { false } ?: return null
    val b = bloquea.cara
    val a = ataca.cara
    if (!b.es("creature") || !a.es("creature")) return null
    val si = "${bloquea.nombre} puede bloquear a ${ataca.nombre}"
    val no = "No. ${bloquea.nombre} no puede bloquear a ${ataca.nombre}."
    val cita = Cita("509.1a", "Quién puede bloquear")
    val textoA = a.sinParentesis.lowercase()
    val textoB = b.sinParentesis.lowercase()
    if (Regex("(^|\\n)[^\\n.]*can't be blocked\\.").find(textoA)?.value?.trim() in setOf("this creature can't be blocked.", "${a.nombre.lowercase()} can't be blocked.")) {
        return Conclusion(no, listOf("Lo dice el texto de ${ataca.nombre}: no se puede bloquear."), listOf(NO_PUEDE, cita))
    }
    if (Regex("(^|\\n)(this creature|${Regex.escape(b.nombre.lowercase())}) can't block\\.").containsMatchIn(textoB)) {
        return Conclusion(no, listOf("Lo dice el texto de ${bloquea.nombre}: no puede bloquear."), listOf(NO_PUEDE, cita))
    }
    if ("block" in textoA || "block" in textoB || RARAS_AL_BLOQUEAR.any { a.tiene(it) || b.tiene(it) } || a.propias.any { it.endsWith("walk") }) return null
    if (a.tiene("flying") && !b.tiene("flying") && !b.tiene("reach")) {
        return Conclusion(no, listOf("${ataca.nombre} vuela, y ${bloquea.nombre} no vuela ni tiene alcance."), listOf(Cita("702.9b", "Vuela"), Cita("702.17b", "Alcance")))
    }
    if (protegidaDe(a, b) ?: return null) {
        return Conclusion(no, listOf("${ataca.nombre} tiene protección contra ella."), listOf(Cita("702.16f", "Protección al bloquear")))
    }
    if (a.tiene("menace")) {
        return Conclusion("Sola no: ${ataca.nombre} tiene amenaza.", listOf("Hacen falta dos criaturas o más para bloquearla.", "Con otra criatura, $si."), listOf(Cita("702.111b", "Amenaza")))
    }
    return Conclusion("Sí. $si.", listOf("Tiene que estar enderezada.", "Da igual que acabe de entrar: el mareo no impide bloquear."), listOf(cita, Cita("302.6", "Mareo de invocación")))
}

private val RARAS_AL_BLOQUEAR = listOf("shadow", "fear", "intimidate", "horsemanship", "skulk")

private val DESTRUYE = Regex("[Dd]estroy target ([^.\\n]+?)(?:\\.|\\n)")
private val EXILIA = Regex("[Ee]xile target ([^.\\n]+?)(?:\\.|\\n)")
private val DEVUELVE = Regex("[Rr]eturn target ([^.\\n]+?) to its owner's hand")
private val DANA = Regex("deals (\\d+) damage to (any target|target ([^.\\n]+?))(?:\\.|\\n)")
private val DANA_A_TODAS = Regex("deals (\\d+) damage to each creature(?: and each (?:player|planeswalker|opponent))?(?:\\.|\\n)")
private val ARRASA = Regex("[Dd]estroy all ([^.\\n]+?)(?:\\.|\\n)")

/** Si una carta destruye, exilia, devuelve o mata a otra. */
private fun quitar(nombradas: List<Nombrada>, ideas: Set<String>, conCifras: Boolean): Conclusion? {
    val (quien, cual) = papeles(nombradas, VERBOS_QUITAR) { c -> listOf(DESTRUYE, EXILIA, DEVUELVE, DANA, ARRASA, DANA_A_TODAS).any { it.containsMatchIn(c.cara.sinParentesis + "\n") } } ?: return null
    val cara = cual.cara
    val q = quien.nombre
    val n = cual.nombre
    if (cara.es("instant") || cara.es("sorcery")) return null
    val texto = quien.cara.sinParentesis + "\n"
    val matar = "matar" in ideas || "morir" in ideas || "destruir" in ideas

    ARRASA.find(texto)?.takeIf { matar }?.let { m ->
        if (DESTRUYE.containsMatchIn(texto) || m.range.first != texto.indexOf(m.value)) return null
        val frase = m.groupValues[1].replace(Regex("(creature|artifact|enchantment|land|planeswalker|permanent)s\\b"), "$1")
        val encaje = encaja(frase.replace(" and ", " or "), cara) ?: return null
        val cita = Cita("701.8a", "Destruir")
        return when {
            encaje is Encaje.No -> Conclusion("No. $q no destruye a $n.", listOf("No le afecta, porque ${encaje.porque}."), listOf(cita))
            encaje is Encaje.Segun -> null
            cara.tiene("indestructible") -> indestructible(q, n)
            "indestructible" in cara.sinParentesis.lowercase() -> null
            else -> Conclusion("Sí. $q destruye a $n.", listOf("No hace objetivo, así que ni antimaleficio, ni velo, ni protección la salvan."), listOf(cita, Cita("115.10a", "Qué es un objetivo")))
        }
    }

    DANA_A_TODAS.find(texto)?.takeIf { matar && cara.es("creature") }?.let { m ->
        if (protegidaDe(cara, quien.cara) ?: return null) {
            return Conclusion("No. $n tiene protección contra $q.", listOf("El daño que le haría se previene."), listOf(Cita("702.16e", "Protección y daño")))
        }
        return if (cara.tiene("indestructible")) indestructible(q, n) else porDano(q, n, m.groupValues[1].toInt(), cara, listOf("No hace objetivo, así que ni antimaleficio ni velo la salvan."))
    }

    val dano = DANA.find(texto).takeIf { matar }
    // Puede que digan cuánta resistencia tiene ahora.
    if (conCifras && (dano != null || DANA_A_TODAS.containsMatchIn(texto))) return null
    val patron = when {
        "exiliar" in ideas -> EXILIA
        "rebotar" in ideas -> DEVUELVE
        "objetivo" in ideas -> listOf(DESTRUYE, EXILIA, DEVUELVE).firstOrNull { it.containsMatchIn(texto) } ?: DANA
        DESTRUYE.containsMatchIn(texto) -> DESTRUYE
        dano != null -> DANA
        else -> EXILIA
    }
    val golpe = patron.findAll(texto).toList().singleOrNull() ?: return null
    val frase = if (patron == DANA) golpe.groupValues[3] else golpe.groupValues[1]
    val encaje = if (patron == DANA && frase.isEmpty()) {
        if (cara.es("creature") || cara.es("planeswalker") || cara.es("battle")) Encaje.Si else Encaje.No("no es una criatura, un planeswalker ni una batalla")
    } else {
        encaja(frase, cara) ?: return null
    }
    val objetivo = Cita("115.1", "Objetivos")
    if (encaje is Encaje.No) return Conclusion("No. $q no puede hacer objetivo a $n.", listOf("No sirve, porque ${encaje.porque}."), listOf(objetivo))

    val suyo = cara.sinParentesis.lowercase()
    if ("can't be the target" in suyo || "hexproof from" in suyo) return null
    if (cara.tiene("shroud")) return Conclusion("No. $n tiene velo.", listOf("Nadie la puede hacer objetivo, ni siquiera quien la controla."), listOf(Cita("702.18a", "Velo")))
    if (protegidaDe(cara, quien.cara) ?: return null) {
        return Conclusion("No. $n tiene protección contra $q.", listOf("Por eso no la puede hacer objetivo."), listOf(Cita("702.16b", "Protección")))
    }
    if (patron == DESTRUYE && cara.tiene("indestructible")) return indestructible(q, n)

    val pasos = mutableListOf<String>()
    val citas = mutableListOf(objetivo)
    val hace = when (patron) {
        DESTRUYE -> "destruye a"
        EXILIA -> "exilia a"
        DEVUELVE -> "devuelve a la mano a"
        else -> {
            val hecho = golpe.groupValues[1].toInt()
            if (matar && cara.es("creature")) {
                if (cara.tiene("indestructible")) return indestructible(q, n)
                val c = porDano(q, n, hecho, cara, emptyList()) ?: return null
                if (c.titular.startsWith("No")) return c
                citas += c.citas
                pasos += c.pasos
                "mata a"
            } else {
                "puede hacer objetivo a"
            }
        }
    }
    val condicion = (encaje as? Encaje.Segun)?.condicion
    var titular = if (condicion == null) "Sí. $q $hace $n." else "Sí, $q $hace $n si $condicion."
    if (cara.tiene("hexproof")) {
        citas += Cita("702.11b", "Antimaleficio")
        titular = "No, si $n es de un rival: tiene antimaleficio."
        pasos.add(0, "Si la controlas tú, sí la puedes hacer objetivo.")
    }
    cara.propias.firstOrNull { it.startsWith("ward ") }?.let {
        citas += Cita("702.21a", "Rebatir")
        pasos += "Si es de un rival, tiene rebatir ${it.removePrefix("ward ").uppercase()}: si no lo pagas, se contrarresta $q."
    }
    if (pasos.isEmpty()) pasos += "Solo con lo que dicen las dos cartas: mira si otra le da antimaleficio, protección o indestructible."
    return Conclusion(titular, pasos, citas)
}

/** Si [hecho] de daño basta para matar a [cual]. */
private fun porDano(quien: String, cual: String, hecho: Int, cara: Cara, ademas: List<String>): Conclusion? {
    val aguanta = cara.resistencia?.toIntOrNull() ?: return null
    val cita = listOf(Cita("704.5g", "Daño letal"))
    if (hecho < aguanta) return Conclusion("No. $quien hace $hecho de daño y $cual tiene resistencia $aguanta.", listOf("Moriría si ya tuviera ${aguanta - hecho} de daño este turno."), cita)
    return Conclusion("Sí. $quien mata a $cual.", listOf("Hace $hecho de daño, y $cual tiene resistencia $aguanta si nada se la ha subido.") + ademas, cita)
}

private fun indestructible(quien: String, cual: String) = Conclusion(
    "No. $cual es indestructible.",
    listOf("$quien no la destruye. Sí se puede exiliar, sacrificar o devolver a la mano."),
    listOf(Cita("702.12b", "Indestructible")),
)

private fun atacarYa(carta: Carta): Conclusion? {
    val cara = carta.cara
    val n = carta.nombre
    if (!cara.es("creature")) return null
    val cita = Cita("302.6", "Mareo de invocación")
    return when {
        cara.tiene("defender") -> Conclusion("No. $n tiene defensor.", listOf("No puede atacar, ni este turno ni otro."), listOf(Cita("702.3b", "Defensor")))
        cara.tiene("haste") -> Conclusion("Sí. $n tiene prisa.", listOf("Puede atacar el mismo turno que entra."), listOf(Cita("702.10b", "Prisa"), cita))
        "haste" in cara.sinParentesis.lowercase() -> null
        else -> Conclusion("No. $n no tiene prisa.", listOf("Para atacar tienes que controlarla desde que empezó tu turno.", "Bloquear sí puede."), listOf(cita, Cita("702.10b", "Prisa")))
    }
}

private fun lanzarAhora(carta: Carta): Conclusion? {
    val cara = carta.cara
    val n = carta.nombre
    val cita = Cita("117.1a", "Cuándo se lanza cada cosa")
    return when {
        cara.es("land") -> Conclusion("No. $n es una tierra.", listOf("Las tierras se juegan en tu fase principal, con la pila vacía."), listOf(Cita("305.1", "Jugar tierras")))
        cara.es("instant") -> Conclusion("Sí. $n es un instantáneo.", listOf("Se puede lanzar siempre que tengas prioridad, en el turno de cualquiera."), listOf(cita))
        cara.tiene("flash") -> Conclusion("Sí. $n tiene destello.", listOf("Se lanza cuando podrías lanzar un instantáneo."), listOf(Cita("702.8a", "Destello"), cita))
        "flash" in cara.sinParentesis.lowercase() || carta.caras.size > 1 -> null
        else -> Conclusion("No. $n no es un instantáneo ni tiene destello.", listOf("Solo en tu fase principal y con la pila vacía."), listOf(cita, Cita("702.8a", "Destello")))
    }
}

private fun haceObjetivo(carta: Carta): Conclusion? {
    val cara = carta.cara
    if (cara.es("creature") || cara.es("land") || carta.caras.size > 1) return null
    val si = Regex("\\btargets?\\b").containsMatchIn(cara.sinParentesis) || "Aura" in cara.tipo
    val citas = listOf(Cita("115.10a", "Qué es un objetivo"))
    return if (si) Conclusion("Sí. ${carta.nombre} hace objetivo.", listOf("Se elige al lanzarla o al activar la habilidad."), citas)
    else Conclusion("No. ${carta.nombre} no hace objetivo.", listOf("Su texto inglés no dice «target», así que ni antimaleficio ni velo protegen de ella."), citas)
}

private val VERBOS_CONTRA = setOf("contrarrest", "contrahechiz", "respond")
private val VERBOS_QUITAR = setOf("destru", "mat", "exil", "objetiv", "apunt", "devuelv", "rebot", "muer")

/** Quién hace y a quién. Lo hace la única que [sabe], por su texto; si no se sabe por ahí, por cómo se ha dicho. */
private fun papeles(nombradas: List<Nombrada>, verbos: Set<String>, sabe: (Carta) -> Boolean): Pair<Carta, Carta>? {
    val (a, b) = nombradas.distinctBy { it.carta }.takeIf { it.size == 2 } ?: return null
    val porTexto = listOf(a, b).filter { sabe(it.carta) }
    val verboA = a.antes.any { p -> verbos.any { p.startsWith(it) } }
    val verboB = b.antes.any { p -> verbos.any { p.startsWith(it) } }
    val primera = when {
        porTexto.size == 1 -> porTexto[0] === a
        // «Bloqueo con X a Y» y «bloquear a X con Y».
        verboA && a.antes.last() == "con" -> true
        (verboA || verboB) && b.antes.lastOrNull() == "con" -> false
        // «Ataco con X y bloquea Y» frente a «X bloquea a Y».
        verboB -> b.antes.last() == "a" || a.antes.none { it.startsWith("atac") }
        // «¿Puede bloquear X a Y?»
        verboA && b.antes.lastOrNull() == "a" -> true
        else -> return null
    }
    return if (primera) a.carta to b.carta else b.carta to a.carta
}
