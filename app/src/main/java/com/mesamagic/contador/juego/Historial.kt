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
    // Deshacer anula siempre lo último que no sea una tirada, así que basta con volver a la cuenta anterior.
    val cuentas = ArrayDeque(listOf(Cuenta(config)))
    val tramos = mutableListOf(Tramo(cuentas.last()))
    for (cambio in cambios) {
        if (cambio is Deshacer) {
            cuentas.removeLast()
            continue
        }
        val antes = cuentas.last()
        val despues = antes.con(cambio)
        if (cambio !is Tirada) cuentas.addLast(despues)
        if (tramos.last().desde.turnoId != despues.turnoId) tramos += Tramo(despues)
        if (cambio !is Turno) tramos.last().lineas += linea(cambio, antes, despues, cambio.id in anulados)
    }
    return tramos.filter { it.desde.turnoId != null || it.lineas.isNotEmpty() }.asReversed().map {
        GrupoTurno(it.desde.ronda, it.desde.turno, it.desde.turnoId in anulados, it.lineas.asReversed())
    }
}

/** Lo que acaban de cambiar las vidas de alguien: con sus toques aún abiertos o, si no, al quitar a cada rival. */
fun Partida.aviso(jugador: Int, ahora: Long): Int? {
    fun reciente(c: Cambio) = ahora - c.hora in 0 until AGRUPAR_MS
    val toque = ajustesAbiertos().lastOrNull {
        it.jugador == jugador && reciente(it) && (it.contador == Contador.VIDA || it.contador == Contador.COMANDANTE)
    }
    if (toque != null) return if (toque.contador == Contador.VIDA) toque.cantidad else -toque.cantidad
    val aTodos = cambios.lastOrNull { it !is Ajuste && it !is Tirada } as? CadaRival
    return aTodos?.takeIf(::reciente)?.para(jugador)?.takeIf { it != 0 }
}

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
        is Elegido -> {
            val quien = config.nombre(cambio.jugador)
            when {
                !cambio.si -> con("$quien deja de contar ${cambio.contador.enFrase}", null, cambio.jugador)
                cambio.contador == Contador.MANA ->
                    con("$quien empieza a contar ${cambio.contador.enFrase}", null, cambio.jugador)
                else -> con(
                    texto(Ajuste(cambio.id, cambio.hora, cambio.jugador, cambio.contador, 1), config),
                    valor(cambio.contador), cambio.jugador,
                )
            }
        }
        is Vaciado -> con("${config.nombre(cambio.jugador)} vacía su maná", valor(Contador.MANA), cambio.jugador)
        is Tirada -> Linea(cambio, texto(cambio, config), null, null, anulada)
        is Tomado -> con(
            config.nombre(cambio.jugador) + if (cambio.titulo == Titulo.MONARCA) " es monarca" else " toma la iniciativa",
            null,
            cambio.jugador,
        )
        is CadaRival -> {
            val aQuien = cambio.rivales.singleOrNull()?.let(config::nombre) ?: "cada rival"
            val gana = if (cambio.gana > 0) " y gana ${cambio.gana}" else ""
            val texto = "${config.nombre(cambio.jugador)} quita ${vidas(cambio.cantidad)} a $aQuien$gana"
            con(texto, if (cambio.gana > 0) valor(Contador.VIDA) else null, cambio.jugador)
        }
        is CambioDeMomento -> {
            val texto = if (cambio.momento == Momento.DIA) "Se hace de día" else "Se hace de noche"
            Linea(cambio, texto, null, null, anulada)
        }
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
        Contador.TESOROS, Contador.PISTAS, Contador.COMIDA, Contador.ENERGIA ->
            "$quien ${if (sube) "consigue" else "gasta"} ${a.contador.contado(n)}"
        Contador.EXPERIENCIA -> "$quien ${if (sube) "gana" else "pierde"} $n de experiencia"
        Contador.TORMENTA -> "$quien ${if (sube) "sube" else "baja"} $n la tormenta"
        Contador.MANA -> "$quien ${if (sube) "añade" else "gasta"} $n de maná ${Mana.entries[a.origen!!].name.lowercase()}"
    }
}

private fun texto(t: Tirada, config: Config): String = when (t.que) {
    Azar.MONEDA -> "Moneda: ${if (t.resultado == 1) "cara" else "sello"}"
    Azar.RIVAL -> "Rival al azar: ${config.nombre(t.resultado)}"
    else -> "Dado de ${t.que.caras}: ${t.resultado}"
}

private fun Contador.contado(n: Int) = when (this) {
    Contador.TESOROS -> if (n == 1) "1 tesoro" else "$n tesoros"
    Contador.PISTAS -> if (n == 1) "1 pista" else "$n pistas"
    Contador.COMIDA -> if (n == 1) "1 comida" else "$n comidas"
    else -> "$n de $enFrase"
}

/** Su nombre en medio de una frase. */
private val Contador.enFrase
    get() = when (this) {
        Contador.MANA -> "maná flotante"
        Contador.RADIACION -> "radiación"
        Contador.ENERGIA -> "energía"
        else -> name.lowercase()
    }

private fun vidas(n: Int) = if (n == 1) "1 vida" else "$n vidas"

private fun valor(contador: Contador): (Numeros) -> String = when (contador) {
    Contador.VIDA, Contador.COMANDANTE -> { n -> "${n.vida}" }
    Contador.VENENO -> { n -> "${n.veneno}" }
    Contador.RADIACION -> { n -> "${n.radiacion}" }
    Contador.IMPUESTO -> { n -> "+${n.lanzamientos * 2}" }
    Contador.MANA -> { n -> "${n.mana.sum()}" }
    else -> { n -> "${n.recursos[contador] ?: 0}" }
}
