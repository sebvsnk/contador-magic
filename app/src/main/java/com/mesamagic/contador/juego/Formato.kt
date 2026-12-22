package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.IMPUESTO
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VENENO

enum class Contador { VIDA, COMANDANTE, VENENO, RADIACION, IMPUESTO }

/** [contadores] sigue el orden en que se ven en la mesa. La vida no está porque la tienen todos. */
enum class Formato(val titulo: String, val vidas: Int, val contadores: List<Contador>) {
    COMMANDER("Commander", 40, listOf(COMANDANTE, VENENO, RADIACION, IMPUESTO)),
    BRAWL("Brawl", 30, listOf(VENENO, IMPUESTO)),
    ESTANDAR("Estándar", 20, listOf(VENENO)),
    MODERN("Modern", 20, listOf(VENENO)),
    PAUPER("Pauper", 20, listOf(VENENO)),
    LIBRE("A tu medida", 30, listOf(COMANDANTE, VENENO, RADIACION, IMPUESTO)),
}

fun Formato.vidasIniciales(jugadores: Int): Int = if (this == Formato.BRAWL && jugadores == 2) 25 else vidas

/** En estos formatos se puede anotar qué comandante lleva cada uno. */
val Formato.tieneComandante: Boolean get() = this == Formato.COMMANDER || this == Formato.BRAWL
