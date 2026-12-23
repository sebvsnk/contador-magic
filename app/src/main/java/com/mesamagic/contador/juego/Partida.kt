package com.mesamagic.contador.juego

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** La ilustración de una carta. [id] es el de la carta en Scryfall. */
@Serializable
data class Arte(val id: String, val url: String, val artista: String)

@Serializable
data class Jugador(val nombre: String = "", val comandante: String = "", val arte: Arte? = null)

@Serializable
data class Config(val formato: Formato, val vidas: Int, val jugadores: List<Jugador>, val empieza: Int)

fun Config.nombre(i: Int): String = jugadores[i].nombre.ifBlank { "Jugador ${i + 1}" }

/** Algo que pasó en la mesa. El nombre guardado es fijo: renombrar una clase no debe invalidar partidas. */
@Serializable
sealed interface Cambio {
    val id: Int
    val hora: Long
}

/** [hora] es la del último toque del grupo. [origen] es de quién es el comandante o, en el maná, su [Mana]. */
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

/** SIGUE evita la eliminación (Ángel de platino); SALE elimina a quien se rinde o pierde por otra causa. */
enum class Marca { SIGUE, SALE }

/** El turno pasa a [jugador]. */
@Serializable
@SerialName("turno")
data class Turno(override val id: Int, override val hora: Long, val jugador: Int) : Cambio

/** Radiación resuelta al empezar el turno: cada carta que no era tierra quita una vida y un punto. */
@Serializable
@SerialName("molida")
data class Molida(
    override val id: Int,
    override val hora: Long,
    val jugador: Int,
    val molidas: Int,
    val noTierras: Int,
) : Cambio

/** [marca] nula: vuelve a contar como los demás. */
@Serializable
@SerialName("marca")
data class Marcado(override val id: Int, override val hora: Long, val jugador: Int, val marca: Marca?) : Cambio

/** Alguien pone en su panel uno de los contadores de los tres puntos, que empieza en 1 salvo el maná, o lo quita. */
@Serializable
@SerialName("elegido")
data class Elegido(
    override val id: Int,
    override val hora: Long,
    val jugador: Int,
    val contador: Contador,
    val si: Boolean,
) : Cambio

/** El maná flotante de alguien se queda a 0. */
@Serializable
@SerialName("vaciado")
data class Vaciado(override val id: Int, override val hora: Long, val jugador: Int) : Cambio

/** Anula otro cambio, que sigue en la lista para que se vea tachado. */
@Serializable
@SerialName("deshacer")
data class Deshacer(override val id: Int, override val hora: Long, val anula: Int) : Cambio
