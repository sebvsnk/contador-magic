package com.mesamagic.contador.juego

import kotlinx.serialization.Serializable

private const val MAX_RECIENTES = 12

/** Un comandante con el que se ha jugado hace poco, o el de un mazo guardado. Sin [arte] si se escribió sin elegir su carta. */
@Serializable
data class Reciente(val comandante: String, val arte: Arte? = null)

private fun String.clave() = trim().lowercase()

/** Los mazos guardados se buscan por el nombre: van por orden alfabético. Uno repetido se cambia por el nuevo. */
fun List<Reciente>.conMazo(mazo: Reciente): List<Reciente> {
    val antes = find { it.comandante.clave() == mazo.comandante.clave() }
    return (sinMazo(mazo.comandante) + mazo.copy(comandante = mazo.comandante.trim(), arte = mazo.arte ?: antes?.arte))
        .sortedBy { it.comandante.clave() }
}

fun List<Reciente>.sinMazo(comandante: String) = filter { it.comandante.clave() != comandante.clave() }
fun List<Reciente>.tiene(comandante: String) = any { it.comandante.clave() == comandante.clave() }

/** Con los de una partida que empieza delante. Uno repetido conserva la ilustración que ya tenía. */
fun List<Reciente>.con(config: Config): List<Reciente> {
    val jugados = config.jugadores.map { Reciente(it.comandante.trim(), it.arte) }.filter { it.comandante.isNotEmpty() }
    return (jugados + this).groupBy { it.comandante.clave() }.values
        .map { iguales -> iguales.first().copy(arte = iguales.firstNotNullOfOrNull { it.arte }) }
        .take(MAX_RECIENTES)
}
