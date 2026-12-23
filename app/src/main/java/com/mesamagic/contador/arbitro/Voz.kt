package com.mesamagic.contador.arbitro

/** Cómo puede escuchar la tablet en español. */
enum class Oido {
    /** Sin internet: el audio no sale de la tablet. */
    LISTO,

    /** Android lo tiene, pero hay que descargarlo. */
    DESCARGABLE,
    DESCARGANDO,

    /** Solo mandando el audio al servicio de dictado de la tablet. */
    INTERNET,
    NINGUNO,
}

enum class Fallo(val aviso: String) {
    NADA("No he oído nada"),
    MICROFONO("No puedo usar el micrófono"),
    SIN_RED("No hay conexión"),
    SIN_IDIOMA("El dictado en español no está listo"),
    OTRO("El dictado ha fallado"),
}

interface Oyente {
    /** Todo lo que se lleva oído, que puede cambiar. */
    fun oye(texto: String)

    /** El volumen, de 0 a 1. */
    fun nivel(cuanto: Float)

    /** [texto] puede venir aunque haya fallado a la mitad. */
    fun acaba(texto: String, fallo: Fallo?)
}

/** Pasa la voz a texto. Se usa siempre desde el hilo principal, y llama a los suyos desde él. */
interface Dictado {
    /** Si hay permiso para usar el micrófono. */
    val permitido: Boolean

    fun mirar(alSaber: (Oido) -> Unit)

    /** Pide a Android que descargue el español. */
    fun bajar()

    /** [conInternet] solo si la persona lo ha aceptado. [pistas] son palabras que es probable que se digan. */
    fun escuchar(conInternet: Boolean, pistas: List<String>, oyente: Oyente)

    /** Deja de escuchar y da lo que haya oído. */
    fun terminar()

    /** Deja de escuchar y no da nada. */
    fun soltar()
}

/**
 * Junta lo que se va oyendo. Tras una pausa hay dictados que empiezan de cero, y al acabar solo dan el último trozo;
 * otros siguen con todo lo anterior.
 */
class Dicho {
    private var antes = ""
    private var ahora = ""
    val todo get() = "$antes $ahora".trim()

    /** Vuelve a hablar después de una pausa. */
    fun empieza() {
        antes = todo
        ahora = ""
    }

    fun oye(texto: String): String {
        ahora = texto.trim()
        if (ahora.length >= antes.length && parecido(ahora.take(antes.length).lowercase(), antes.lowercase(), YA_LO_TRAE) > 0) antes = ""
        return todo
    }

    private companion object {
        const val YA_LO_TRAE = 0.7
    }
}

/** Lee en voz alta, en español. */
interface Lectura {
    fun leer(texto: String, alAcabar: () -> Unit)
    fun callar()
    fun soltar()
}

/** Como se leen los símbolos de las cartas. */
fun paraLeer(texto: String): String = SIMBOLO.replace(texto) { m ->
    when (val s = m.groupValues[1]) {
        "W" -> "blanco"
        "U" -> "azul"
        "B" -> "negro"
        "R" -> "rojo"
        "G" -> "verde"
        "C" -> "incoloro"
        "T" -> "girar"
        "Q" -> "enderezar"
        else -> s.replace("/", " o ")
    }
}

val SIMBOLO = Regex("\\{([^}]+)\\}")
