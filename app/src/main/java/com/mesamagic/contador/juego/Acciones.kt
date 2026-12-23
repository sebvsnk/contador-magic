package com.mesamagic.contador.juego

import kotlin.random.Random

/** Los toques seguidos en el mismo contador se guardan como un solo cambio. */
const val AGRUPAR_MS = 2500L

private fun Partida.siguienteId() = (cambios.maxOfOrNull { it.id } ?: 0) + 1

fun Partida.ajustar(jugador: Int, contador: Contador, cantidad: Int, hora: Long, origen: Int? = null): Partida {
    require((contador == Contador.COMANDANTE || contador == Contador.MANA) == (origen != null)) {
        "Solo tienen origen el daño de comandante y el maná"
    }
    if (contador != Contador.VIDA) {
        if (contador !in config.formato.run { fijos + extras }) return this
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

/** Ajustes a los que todavía se puede sumar un toque: los posteriores a cualquier otro cambio que no sea una tirada. */
internal fun Partida.ajustesAbiertos(): List<Ajuste> =
    cambios.takeLastWhile { it is Ajuste || it is Tirada }.filterIsInstance<Ajuste>()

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

/** Lo pone a la vista en el panel de [jugador]. Si ya estaba, no cambia nada. */
fun Partida.elegir(jugador: Int, contador: Contador, hora: Long): Partida =
    if (contador !in config.formato.extras || contador in estado().jugadores[jugador].elegidos) this
    else copy(cambios = cambios + Elegido(siguienteId(), hora, jugador, contador, si = true))

/** Solo si está a 0: así no se pierde nada al quitarlo. */
fun Partida.quitar(jugador: Int, contador: Contador, hora: Long): Partida {
    val suyo = estado().jugadores[jugador]
    if (contador !in suyo.elegidos || suyo.valor(contador) != 0) return this
    return copy(cambios = cambios + Elegido(siguienteId(), hora, jugador, contador, si = false))
}

fun Partida.vaciarMana(jugador: Int, hora: Long): Partida =
    if (estado().jugadores[jugador].valor(Contador.MANA) == 0) this
    else copy(cambios = cambios + Vaciado(siguienteId(), hora, jugador))

fun Partida.tomar(jugador: Int, titulo: Titulo, hora: Long): Partida {
    val e = estado()
    if (e.jugadores[jugador].causa != null || e.titulos[titulo] == jugador) return this
    return copy(cambios = cambios + Tomado(siguienteId(), hora, jugador, titulo))
}

/** La primera vez se hace de día; luego se alterna. */
fun Partida.cambiarMomento(hora: Long): Partida {
    val momento = if (estado().momento == Momento.DIA) Momento.NOCHE else Momento.DIA
    return copy(cambios = cambios + CambioDeMomento(siguienteId(), hora, momento))
}

/** Lo que gana en total quien quita [cantidad] vidas a cada uno de sus [rivales]. */
fun Gana.total(cantidad: Int, rivales: Int): Int = when (this) {
    Gana.NADA -> 0
    Gana.LO_DE_UNO -> cantidad
    Gana.LO_DE_TODOS -> cantidad * rivales
}

fun Partida.quitarACadaRival(jugador: Int, cantidad: Int, gana: Gana, hora: Long): Partida {
    require(cantidad > 0) { "Tienen que perder algo, no $cantidad" }
    val e = estado()
    val rivales = e.rivales(jugador)
    if (e.jugadores[jugador].causa != null || rivales.isEmpty()) return this
    val total = gana.total(cantidad, rivales.size)
    return copy(cambios = cambios + CadaRival(siguienteId(), hora, jugador, cantidad, rivales, total))
}

/** Lo último que quitó [jugador] a cada rival, para proponérselo otra vez. */
fun Partida.ultimoCadaRival(jugador: Int): CadaRival? =
    vigentes().filterIsInstance<CadaRival>().lastOrNull { it.jugador == jugador }

/** Queda en el historial y no se puede deshacer: así nadie repite a escondidas hasta que le salga bien. */
fun Partida.tirar(que: Azar, azar: Random, hora: Long): Partida {
    val resultado = estado().posibles(que).randomOrNull(azar) ?: return this
    return copy(cambios = cambios + Tirada(siguienteId(), hora, que, resultado))
}

fun Partida.deshacer(hora: Long): Partida {
    val ultimo = vigentes().lastOrNull() ?: return this
    return copy(cambios = cambios + Deshacer(siguienteId(), hora, ultimo.id))
}

fun Partida.anulados(): Set<Int> = cambios.filterIsInstance<Deshacer>().mapTo(HashSet()) { it.anula }

/** Los cambios que cuentan: ni los anulados, ni las propias anulaciones, ni las tiradas, que no cambian nada. */
internal fun Partida.vigentes(): List<Cambio> {
    val anulados = anulados()
    return cambios.filter { it !is Deshacer && it !is Tirada && it.id !in anulados }
}
