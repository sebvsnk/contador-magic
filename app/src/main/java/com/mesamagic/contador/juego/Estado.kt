package com.mesamagic.contador.juego

/** Por qué está eliminado alguien. */
enum class Causa { SIN_VIDAS, VENENO, COMANDANTE, SALE }

const val VENENO_MORTAL = 10
const val COMANDANTE_MORTAL = 21

/** [lanzamientos] son las veces que se ha pagado impuesto; [dano], el recibido de cada comandante. */
data class EstadoJugador(
    val vida: Int,
    val veneno: Int,
    val radiacion: Int,
    val lanzamientos: Int,
    val dano: List<Int>,
    val grieta: Int,
    val marca: Marca?,
    val causa: Causa?,
) {
    fun valor(contador: Contador, origen: Int? = null): Int = when (contador) {
        Contador.VIDA -> vida
        Contador.COMANDANTE -> dano[origen!!]
        Contador.VENENO -> veneno
        Contador.RADIACION -> radiacion
        Contador.IMPUESTO -> lanzamientos
    }
}

/** [muele] es la radiación que quien tiene el turno aún no ha resuelto; 0 si no hay nada que avisar. */
data class Estado(val jugadores: List<EstadoJugador>, val turno: Int, val ronda: Int, val muele: Int) {
    private val enPie get() = jugadores.indices.filter { jugadores[it].causa == null }
    val terminada: Boolean get() = enPie.size <= 1

    /** Nulo mientras se juega, y también si han caído todos. */
    val ganador: Int? get() = enPie.singleOrNull()
}

fun Partida.estado(): Estado = vigentes().fold(Cuenta(config)) { c, cambio -> c.con(cambio) }.estado()

/** Los números de un jugador, sin nada calculado. */
internal data class Numeros(
    val vida: Int,
    val veneno: Int = 0,
    val radiacion: Int = 0,
    val lanzamientos: Int = 0,
    val dano: List<Int>,
    val marca: Marca? = null,
)

/**
 * Lo acumulado hasta un punto de la partida. [avisa] dice si quien tiene el turno lo empezó con radiación
 * y no la ha resuelto: la que se gana en el propio turno no avisa hasta el siguiente.
 */
internal data class Cuenta(
    val config: Config,
    val jugadores: List<Numeros> = config.jugadores.map {
        Numeros(config.vidas, dano = List(config.jugadores.size) { 0 })
    },
    val turno: Int = config.empieza,
    val ronda: Int = 1,
    val turnoId: Int? = null,
    val avisa: Boolean = false,
) {
    fun con(cambio: Cambio): Cuenta = when (cambio) {
        is Ajuste -> cambiar(cambio.jugador) { it.con(cambio) }
        is Turno -> copy(
            turno = cambio.jugador,
            ronda = if (pasaPorQuienEmpezo(cambio.jugador)) ronda + 1 else ronda,
            turnoId = cambio.id,
            avisa = jugadores[cambio.jugador].radiacion > 0,
        )
        is Molida -> cambiar(cambio.jugador) {
            it.copy(vida = it.vida - cambio.noTierras, radiacion = it.radiacion - cambio.noTierras)
        }.copy(avisa = false)
        is Marcado -> cambiar(cambio.jugador) { it.copy(marca = cambio.marca) }
        is Deshacer -> this
    }

    private fun pasaPorQuienEmpezo(hasta: Int): Boolean {
        val n = jugadores.size
        val pasos = (hasta - turno + n - 1) % n + 1
        return (config.empieza - turno + n - 1) % n + 1 <= pasos
    }

    private fun cambiar(i: Int, como: (Numeros) -> Numeros) =
        copy(jugadores = jugadores.mapIndexed { j, n -> if (j == i) como(n) else n })

    fun estado(): Estado {
        val calculados = jugadores.map { n ->
            EstadoJugador(
                n.vida, n.veneno, n.radiacion, n.lanzamientos, n.dano,
                grieta(n.vida, config.vidas), n.marca, n.causa(),
            )
        }
        val activo = calculados[turno]
        return Estado(calculados, turno, ronda, if (avisa && activo.causa == null) activo.radiacion else 0)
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

private fun Numeros.causa(): Causa? = when {
    marca == Marca.SALE -> Causa.SALE
    marca == Marca.SIGUE -> null
    vida <= 0 -> Causa.SIN_VIDAS
    veneno >= VENENO_MORTAL -> Causa.VENENO
    dano.any { it >= COMANDANTE_MORTAL } -> Causa.COMANDANTE
    else -> null
}

private fun grieta(vida: Int, inicial: Int) = when {
    vida * 100 <= inicial * 15 -> 2
    vida * 100 <= inicial * 30 -> 1
    else -> 0
}
