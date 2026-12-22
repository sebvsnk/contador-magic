package com.mesamagic.contador.juego

import kotlin.math.abs

/** [antes] y [despues] son los valores de aquel momento, aunque el cambio se deshiciera luego. */
data class Linea(val cambio: Cambio, val texto: String, val antes: String?, val despues: String?, val anulada: Boolean)

data class GrupoTurno(val ronda: Int, val jugador: Int, val anulado: Boolean, val lineas: List<Linea>)

private class Tramo(val desde: Cuenta) {
    val lineas = mutableListOf<Linea>()
}

/** Lo más nuevo primero, tanto los turnos como sus líneas. */
fun Partida.historial(): List<GrupoTurno> {
    val anulados = anulados()
    // Deshacer anula siempre lo último, así que basta con volver a la cuenta anterior.
    val cuentas = ArrayDeque(listOf(Cuenta(config)))
    val tramos = mutableListOf(Tramo(cuentas.last()))
    for (cambio in cambios) {
        if (cambio is Deshacer) {
            cuentas.removeLast()
            continue
        }
        val antes = cuentas.last()
        val despues = antes.con(cambio)
        cuentas.addLast(despues)
        if (tramos.last().desde.turnoId != despues.turnoId) tramos += Tramo(despues)
        if (cambio !is Turno) tramos.last().lineas += linea(cambio, antes, despues, cambio.id in anulados)
    }
    return tramos.filter { it.desde.turnoId != null || it.lineas.isNotEmpty() }.asReversed().map {
        GrupoTurno(it.desde.ronda, it.desde.turno, it.desde.turnoId in anulados, it.lineas.asReversed())
    }
}

/** Lo que han cambiado las vidas de alguien en el grupo de toques que sigue abierto. */
fun Partida.aviso(jugador: Int, ahora: Long): Int? = ajustesAbiertos().lastOrNull {
    it.jugador == jugador && ahora - it.hora in 0 until AGRUPAR_MS &&
        (it.contador == Contador.VIDA || it.contador == Contador.COMANDANTE)
}?.let { if (it.contador == Contador.VIDA) it.cantidad else -it.cantidad }

private fun linea(cambio: Cambio, antes: Cuenta, despues: Cuenta, anulada: Boolean): Linea {
    val config = antes.config
    fun con(texto: String, valor: ((Numeros) -> String)?, jugador: Int) =
        Linea(cambio, texto, valor?.invoke(antes.jugadores[jugador]), valor?.invoke(despues.jugadores[jugador]), anulada)
    return when (cambio) {
        is Ajuste -> con(texto(cambio, config), valor(cambio.contador), cambio.jugador)
        is Molida -> {
            val pierde = if (cambio.noTierras == 0) "no pierde vidas" else "pierde ${vidas(cambio.noTierras)}"
            val texto = "${config.nombre(cambio.jugador)} muele ${cambio.molidas} por radiación y $pierde"
            con(texto, if (cambio.noTierras == 0) null else valor(Contador.VIDA), cambio.jugador)
        }
        is Marcado -> con(
            config.nombre(cambio.jugador) + when (cambio.marca) {
                Marca.SIGUE -> " sigue en juego"
                Marca.SALE -> " sale de la partida"
                null -> " vuelve a contar"
            },
            null,
            cambio.jugador,
        )
        is Turno, is Deshacer -> error("No tienen línea propia")
    }
}

private fun texto(a: Ajuste, config: Config): String {
    val quien = config.nombre(a.jugador)
    val n = abs(a.cantidad)
    val sube = a.cantidad > 0
    return when (a.contador) {
        Contador.VIDA -> "$quien ${if (sube) "gana" else "pierde"} ${vidas(n)}"
        Contador.COMANDANTE ->
            if (sube) "$quien recibe $n del comandante de ${config.nombre(a.origen!!)}"
            else "Corrección: $n menos de daño de comandante a $quien"
        Contador.VENENO -> "$quien ${if (sube) "recibe" else "pierde"} $n de veneno"
        Contador.RADIACION -> "$quien ${if (sube) "recibe" else "se quita"} $n de radiación"
        Contador.IMPUESTO -> when {
            !sube -> "Corrección del impuesto de $quien"
            n == 1 -> "$quien vuelve a lanzar su comandante"
            else -> "$quien lanza su comandante $n veces más"
        }
    }
}

private fun vidas(n: Int) = if (n == 1) "1 vida" else "$n vidas"

private fun valor(contador: Contador): (Numeros) -> String = when (contador) {
    Contador.VIDA, Contador.COMANDANTE -> { n -> "${n.vida}" }
    Contador.VENENO -> { n -> "${n.veneno}" }
    Contador.RADIACION -> { n -> "${n.radiacion}" }
    Contador.IMPUESTO -> { n -> "+${n.lanzamientos * 2}" }
}
