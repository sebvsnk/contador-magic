package com.mesamagic.contador.juego

import kotlinx.serialization.Serializable

private const val MAX_RECIENTES = 12

/** Un comandante con el que se ha jugado hace poco. Sin [arte] si se escribió sin elegir su carta. */
@Serializable
data class Reciente(val comandante: String, val arte: Arte? = null)

/** Con los de una partida que empieza delante. Uno repetido conserva la ilustración que ya tenía. */
fun List<Reciente>.con(config: Config): List<Reciente> {
    val jugados = config.jugadores.map { Reciente(it.comandante.trim(), it.arte) }.filter { it.comandante.isNotEmpty() }
    return (jugados + this).groupBy { it.comandante.lowercase() }.values
        .map { iguales -> iguales.first().copy(arte = iguales.firstNotNullOfOrNull { it.arte }) }
        .take(MAX_RECIENTES)
}
