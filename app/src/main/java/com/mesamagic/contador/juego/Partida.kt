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

/**
 * Lo que dice la mesa de alguien. SIGUE y PIERDE contestan a la pregunta de cuando se queda sin vidas o le llega otro
 * motivo para perder. SALE elimina a quien se rinde o pierde por otra causa.
 */
enum class Marca { SIGUE, PIERDE, SALE }

/** De cuando la app llevaba los turnos. Las partidas de entonces los tienen, y cada uno vaciaba el maná y la tormenta. */
@Serializable
@SerialName("turno")
data class Turno(override val id: Int, override val hora: Long, val jugador: Int) : Cambio

/** Radiación resuelta: cada carta que no era tierra quita una vida y un punto. */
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

/** Lo que se puede tirar. [caras] son sus resultados posibles; los de JUGADOR dependen de quién siga en juego. */
@Serializable
enum class Azar(val caras: Int) { MONEDA(2), @SerialName("RIVAL") JUGADOR(0), D4(4), D6(6), D8(8), D10(10), D12(12), D20(20) }

/** [resultado] va de 1 a las caras; en la moneda, 1 es cara y 2 es sello. En JUGADOR es quien ha salido. */
@Serializable
@SerialName("tirada")
data class Tirada(override val id: Int, override val hora: Long, val que: Azar, val resultado: Int) : Cambio

/** Lo que solo puede tener una persona a la vez. */
enum class Titulo { MONARCA, INICIATIVA }

/** [jugador] pasa a tener [titulo], lo tuviera quien lo tuviera. */
@Serializable
@SerialName("titulo")
data class Tomado(override val id: Int, override val hora: Long, val jugador: Int, val titulo: Titulo) : Cambio

/** Cuánto gana quien quita vidas a cada rival. */
enum class Gana { NADA, LO_DE_UNO, LO_DE_TODOS }

/** Cada uno de los [rivales], que son quienes seguían en juego, pierde [cantidad] vidas, y [jugador] suma [gana]. */
@Serializable
@SerialName("cadaRival")
data class CadaRival(
    override val id: Int,
    override val hora: Long,
    val jugador: Int,
    val cantidad: Int,
    val rivales: List<Int>,
    val gana: Int,
) : Cambio {
    /** Con un solo rival, lo de uno y lo de todos es lo mismo. */
    val comoGana: Gana get() = when (gana) {
        0 -> Gana.NADA
        cantidad -> Gana.LO_DE_UNO
        else -> Gana.LO_DE_TODOS
    }

    /** Lo que cambian las vidas de alguien. */
    fun para(quien: Int): Int = when (quien) {
        in rivales -> -cantidad
        jugador -> gana
        else -> 0
    }
}

enum class Momento { DIA, NOCHE }

/** Se hace de día o de noche para toda la mesa. */
@Serializable
@SerialName("momento")
data class CambioDeMomento(override val id: Int, override val hora: Long, val momento: Momento) : Cambio

/** Anula otro cambio, que sigue en la lista para que se vea tachado. */
@Serializable
@SerialName("deshacer")
data class Deshacer(override val id: Int, override val hora: Long, val anula: Int) : Cambio
