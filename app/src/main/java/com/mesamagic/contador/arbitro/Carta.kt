package com.mesamagic.contador.arbitro

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Una cara de una carta. Los textos en inglés son los que valen; los españoles, los de su última impresión. */
@Serializable
data class Cara(
    @SerialName("n") val nombre: String,
    @SerialName("e") val nombreEs: String? = null,
    @SerialName("t") val tipo: String,
    @SerialName("u") val tipoEs: String? = null,
    @SerialName("c") val coste: String = "",
    @SerialName("x") val texto: String = "",
    @SerialName("y") val textoEs: String? = null,
    /** Letras de «WUBRG». */
    @SerialName("k") val colores: String = "",
    @SerialName("v") val valorMana: Double = 0.0,
    @SerialName("f") val fuerza: String? = null,
    @SerialName("r") val resistencia: String? = null,
) {
    /** El texto sin las aclaraciones entre paréntesis. */
    val sinParentesis: String get() = texto.replace(PARENTESIS, "").trim()

    /** Las habilidades de una palabra que tiene ella, no las que da a otras: «flying», «ward {2}». */
    val propias: List<String> get() = sinParentesis.lines().filter { '.' !in it && ':' !in it && '—' !in it }
        .flatMap { it.split(", ", "; ") }.map { it.trim().lowercase() }.filter { it.isNotEmpty() }

    fun tiene(habilidad: String) = propias.any { it == habilidad || it.startsWith("$habilidad ") }

    fun es(tipoIngles: String) = Regex("\\b$tipoIngles\\b", RegexOption.IGNORE_CASE).containsMatchIn(tipo.substringBefore('—'))

    private companion object {
        val PARENTESIS = Regex("\\s*\\([^)]*\\)")
    }
}

@Serializable
data class Carta(
    @SerialName("c") val caras: List<Cara>,
    @SerialName("i") val identidad: String = "",
    /** Formatos en los que se puede jugar y en los que está prohibida; en los demás no entra. */
    @SerialName("l") val legal: List<String> = emptyList(),
    @SerialName("p") val prohibida: List<String> = emptyList(),
    @SerialName("m") val puedeMandar: Boolean = false,
    /** Aclaraciones oficiales, en inglés. */
    @SerialName("a") val aclaraciones: List<String> = emptyList(),
) {
    val cara get() = caras.first()

    /** Como se le llama en la mesa: en español si se imprimió. */
    val nombre get() = cara.nombreEs ?: cara.nombre
}
