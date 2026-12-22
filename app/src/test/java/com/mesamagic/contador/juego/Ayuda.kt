package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Formato.COMMANDER

fun mesa(n: Int = 4, f: Formato = COMMANDER, empieza: Int = 0) =
    Partida(Config(f, f.vidasIniciales(n), List(n) { Jugador() }, empieza))
