package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.COMIDA
import com.mesamagic.contador.juego.Contador.ENERGIA
import com.mesamagic.contador.juego.Contador.EXPERIENCIA
import com.mesamagic.contador.juego.Contador.IMPUESTO
import com.mesamagic.contador.juego.Contador.MANA
import com.mesamagic.contador.juego.Contador.PISTAS
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.TESOROS
import com.mesamagic.contador.juego.Contador.TORMENTA
import com.mesamagic.contador.juego.Contador.VENENO

enum class Contador {
    VIDA, COMANDANTE, VENENO, RADIACION, IMPUESTO, TESOROS, MANA, ENERGIA, EXPERIENCIA, PISTAS, COMIDA, TORMENTA
}

/** Los tipos de maná. En los cambios se guarda su posición, así que el orden es fijo. */
enum class Mana { BLANCO, AZUL, NEGRO, ROJO, VERDE, INCOLORO }

/** [contadores] son los propios de sus reglas. La vida no está porque la tienen todos. */
enum class Formato(val titulo: String, val vidas: Int, val contadores: List<Contador>) {
    COMMANDER("Commander", 40, listOf(COMANDANTE, VENENO, RADIACION, IMPUESTO)),
    BRAWL("Brawl", 30, listOf(VENENO, IMPUESTO)),
    ESTANDAR("Estándar", 20, listOf(VENENO)),
    MODERN("Modern", 20, listOf(VENENO)),
    PAUPER("Pauper", 20, listOf(VENENO)),
    LIBRE("A tu medida", 30, listOf(COMANDANTE, VENENO, RADIACION, IMPUESTO)),
}

/** Los que están siempre a la vista. */
val Formato.fijos: List<Contador> get() = contadores.filter { it == COMANDANTE || it == IMPUESTO }

private val EXTRAS = listOf(TESOROS, MANA, VENENO, RADIACION, ENERGIA, EXPERIENCIA, PISTAS, COMIDA, TORMENTA)

/** Los que salen con los tres puntos y solo se ven si alguien los elige, en el orden del menú. */
val Formato.extras: List<Contador>
    get() = if (RADIACION in contadores) EXTRAS else EXTRAS - RADIACION - EXPERIENCIA

fun Formato.vidasIniciales(jugadores: Int): Int = if (this == Formato.BRAWL && jugadores == 2) 25 else vidas

/** En estos formatos se puede anotar qué comandante lleva cada uno. */
val Formato.tieneComandante: Boolean get() = this == Formato.COMMANDER || this == Formato.BRAWL
