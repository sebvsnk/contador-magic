package com.mesamagic.contador.juego

/** [lanzamientos] son las veces que se ha pagado impuesto; [dano], el recibido de cada comandante. */
data class EstadoJugador(
    val vida: Int,
    val veneno: Int,
    val radiacion: Int,
    val lanzamientos: Int,
    val dano: List<Int>,
    val grieta: Int,
) {
    fun valor(contador: Contador, origen: Int? = null): Int = when (contador) {
        Contador.VIDA -> vida
        Contador.COMANDANTE -> dano[origen!!]
        Contador.VENENO -> veneno
        Contador.RADIACION -> radiacion
        Contador.IMPUESTO -> lanzamientos
    }
}

data class Estado(val jugadores: List<EstadoJugador>)

fun Partida.estado(): Estado = cambios.fold(Cuenta.inicial(config)) { c, cambio -> c.con(cambio) }.estado(config)

/** Los números de un jugador, sin nada calculado. */
internal data class Numeros(
    val vida: Int,
    val veneno: Int = 0,
    val radiacion: Int = 0,
    val lanzamientos: Int = 0,
    val dano: List<Int>,
)

/** Lo acumulado hasta un punto de la partida. */
internal data class Cuenta(val jugadores: List<Numeros>) {
    fun con(cambio: Cambio): Cuenta = when (cambio) {
        is Ajuste -> cambiar(cambio.jugador) { it.con(cambio) }
    }

    private fun cambiar(i: Int, como: (Numeros) -> Numeros) =
        copy(jugadores = jugadores.mapIndexed { j, n -> if (j == i) como(n) else n })

    fun estado(config: Config) = Estado(
        jugadores.map { n ->
            EstadoJugador(n.vida, n.veneno, n.radiacion, n.lanzamientos, n.dano, grieta(n.vida, config.vidas))
        },
    )

    companion object {
        fun inicial(config: Config): Cuenta {
            val n = config.jugadores.size
            return Cuenta(List(n) { Numeros(config.vidas, dano = List(n) { 0 }) })
        }
    }
}

private fun Numeros.con(a: Ajuste): Numeros = when (a.contador) {
    Contador.VIDA -> copy(vida = vida + a.cantidad)
    Contador.COMANDANTE -> copy(
        vida = vida - a.cantidad,
        dano = dano.mapIndexed { i, d -> if (i == a.origen) d + a.cantidad else d },
    )
    Contador.VENENO -> copy(veneno = veneno + a.cantidad)
    Contador.RADIACION -> copy(radiacion = radiacion + a.cantidad)
    Contador.IMPUESTO -> copy(lanzamientos = lanzamientos + a.cantidad)
}

private fun grieta(vida: Int, inicial: Int) = when {
    vida * 100 <= inicial * 15 -> 2
    vida * 100 <= inicial * 30 -> 1
    else -> 0
}
