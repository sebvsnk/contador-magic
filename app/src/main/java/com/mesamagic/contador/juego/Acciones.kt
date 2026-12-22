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

fun Partida.pasarTurno(hora: Long): Partida {
    val e = estado()
    if (e.terminada) return this
    val n = e.jugadores.size
    val siguiente = (1..n).map { (e.turno + it) % n }.first { e.jugadores[it].causa == null }
    return copy(cambios = cambios + Turno(siguienteId(), hora, siguiente))
}

/** Resuelve la radiación de quien tiene el turno. Con 0 cartas que no eran tierra, solo apaga el aviso. */
fun Partida.moler(noTierras: Int, hora: Long): Partida {
    val e = estado()
    require(noTierras in 0..e.muele) { "Se muelen ${e.muele}, no pueden ser $noTierras" }
    if (e.muele == 0) return this
    return copy(cambios = cambios + Molida(siguienteId(), hora, e.turno, e.muele, noTierras))
}

fun Partida.marcar(jugador: Int, marca: Marca?, hora: Long): Partida =
    if (estado().jugadores[jugador].marca == marca) this
    else copy(cambios = cambios + Marcado(siguienteId(), hora, jugador, marca))

fun Partida.deshacer(hora: Long): Partida {
    val ultimo = vigentes().lastOrNull() ?: return this
    return copy(cambios = cambios + Deshacer(siguienteId(), hora, ultimo.id))
}

fun Partida.anulados(): Set<Int> = cambios.filterIsInstance<Deshacer>().mapTo(HashSet()) { it.anula }

/** Los cambios que cuentan: ni los anulados ni las propias anulaciones. */
internal fun Partida.vigentes(): List<Cambio> {
    val anulados = anulados()
    return cambios.filter { it !is Deshacer && it.id !in anulados }
}
