package com.mesamagic.contador.juego

/** Los toques seguidos en el mismo contador se guardan como un solo cambio. */
const val AGRUPAR_MS = 2500L

private fun Partida.siguienteId() = (cambios.maxOfOrNull { it.id } ?: 0) + 1

fun Partida.ajustar(jugador: Int, contador: Contador, cantidad: Int, hora: Long, origen: Int? = null): Partida {
    require((contador == Contador.COMANDANTE) == (origen != null)) { "Solo el daño de comandante tiene origen" }
    if (contador != Contador.VIDA) {
        if (contador !in config.formato.contadores) return this
        if (estado().jugadores[jugador].valor(contador, origen) + cantidad < 0) return this
    }
    val abierto = ajustesAbiertos().lastOrNull {
        it.jugador == jugador && it.contador == contador && it.origen == origen && hora - it.hora in 0 until AGRUPAR_MS
    }
    val total = (abierto?.cantidad ?: 0) + cantidad
    val resto = if (abierto == null) cambios else cambios - abierto
    // El grupo pasa al final: así «el último cambio» es siempre lo último que se tocó.
    return copy(
        cambios = if (total == 0) resto
        else resto + Ajuste(abierto?.id ?: siguienteId(), hora, jugador, contador, total, origen),
    )
}

/** Ajustes a los que todavía se puede sumar un toque: los posteriores a cualquier otro tipo de cambio. */
internal fun Partida.ajustesAbiertos(): List<Ajuste> =
    cambios.takeLastWhile { it is Ajuste }.filterIsInstance<Ajuste>()
