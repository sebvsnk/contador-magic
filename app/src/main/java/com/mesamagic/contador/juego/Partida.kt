package com.mesamagic.contador.juego

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Jugador(val nombre: String = "", val comandante: String = "")

@Serializable
data class Config(val formato: Formato, val vidas: Int, val jugadores: List<Jugador>, val empieza: Int)

fun Config.nombre(i: Int): String = jugadores[i].nombre.ifBlank { "Jugador ${i + 1}" }

/** Algo que pasó en la mesa. El nombre guardado es fijo: renombrar una clase no debe invalidar partidas. */
@Serializable
sealed interface Cambio {
    val id: Int
    val hora: Long
}

/** [hora] es la del último toque del grupo. [origen] es de quién es el comandante, solo en ese daño. */
@Serializable
@SerialName("ajuste")
data class Ajuste(
    override val id: Int,
    override val hora: Long,
    val jugador: Int,
    val contador: Contador,
    val cantidad: Int,
    val origen: Int? = null,
) : Cambio

/** La partida es la lista de lo que ha pasado; todo lo demás se calcula a partir de ella. */
@Serializable
data class Partida(val config: Config, val cambios: List<Cambio> = emptyList())
