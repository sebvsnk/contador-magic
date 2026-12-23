package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Formato.COMMANDER

fun mesa(n: Int = 4, f: Formato = COMMANDER, empieza: Int = 0) =
    Partida(Config(f, f.vidasIniciales(n), List(n) { Jugador() }, empieza))

/** Un paso de turno como los que apuntaba la app cuando los llevaba: siguen en las partidas guardadas. */
fun Partida.conTurno(jugador: Int) =
    copy(cambios = cambios + Turno((cambios.maxOfOrNull { it.id } ?: 0) + 1, 0, jugador))
