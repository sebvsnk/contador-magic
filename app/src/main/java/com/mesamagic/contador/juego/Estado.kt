package com.mesamagic.contador.juego

/** Por qué está eliminado alguien. */
enum class Causa { SIN_VIDAS, VENENO, COMANDANTE, SALE }

const val VENENO_MORTAL = 10
const val COMANDANTE_MORTAL = 21

private val SIN_MANA = Mana.entries.map { 0 }

/**
 * [lanzamientos] son las veces que se ha pagado impuesto; [dano], el recibido de cada comandante; [mana], el que
 * flota de cada [Mana]. [elegidos] son los contadores de los tres puntos que tiene a la vista, por orden de llegada.
 * [motivo] es lo que le haría perder, lo haya dicho ya la mesa o no.
 */
data class EstadoJugador(
    val vida: Int,
    val veneno: Int,
    val radiacion: Int,
    val lanzamientos: Int,
    val dano: List<Int>,
    val grieta: Int,
    val marca: Marca?,
    val motivo: Causa?,
    val elegidos: List<Contador>,
    val mana: List<Int>,
    private val recursos: Map<Contador, Int>,
) {
    /** Por qué está eliminado, si lo está. La app no elimina a nadie por su cuenta: hay cartas que lo impiden. */
    val causa: Causa? get() = when (marca) {
        Marca.SALE -> Causa.SALE
        Marca.PIERDE -> motivo
        Marca.SIGUE, null -> null
    }

    /** Hay que preguntarle si sigue en juego o ha perdido. Hasta que se conteste, sigue. */
    val duda: Boolean get() = marca == null && motivo != null

    /** El del maná sin [origen] es el total. */
    fun valor(contador: Contador, origen: Int? = null): Int = when (contador) {
        Contador.VIDA -> vida
        Contador.COMANDANTE -> dano[origen!!]
        Contador.VENENO -> veneno
        Contador.RADIACION -> radiacion
        Contador.IMPUESTO -> lanzamientos
        Contador.MANA -> if (origen == null) mana.sum() else mana[origen]
        else -> recursos[contador] ?: 0
    }
}

/**
 * En [titulos] solo están los que ya han salido, con quien los tiene o, si ha caído, nadie. [momento] es nulo hasta que
 * se hace de día o de noche.
 */
data class Estado(
    val jugadores: List<EstadoJugador>,
    val titulos: Map<Titulo, Int?>,
    val momento: Momento?,
) {
    private val enPie get() = jugadores.indices.filter { jugadores[it].causa == null }
    /** Al último en pie puede faltarle contestar si sigue: hasta entonces no ha ganado. */
    val terminada: Boolean get() = enPie.size <= 1 && enPie.none { jugadores[it].duda }

    /** Nulo mientras se juega, y también si han caído todos. */
    val ganador: Int? get() = enPie.singleOrNull()?.takeIf { terminada }

    /** Quienes siguen en juego, sin contar a [de]. */
    fun rivales(de: Int): List<Int> = enPie - de

    /** Lo que puede salir al tirar. */
    fun posibles(que: Azar): List<Int> = if (que == Azar.JUGADOR) enPie else (1..que.caras).toList()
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
    val elegidos: List<Contador> = emptyList(),
    val mana: List<Int> = SIN_MANA,
    val recursos: Map<Contador, Int> = emptyMap(),
)

/** Lo acumulado hasta un punto de la partida. En [titulos] va quien tomó cada uno, siga o no en juego. */
internal data class Cuenta(
    val config: Config,
    val jugadores: List<Numeros> = config.jugadores.map {
        Numeros(config.vidas, dano = List(config.jugadores.size) { 0 })
    },
    val titulos: Map<Titulo, Int> = emptyMap(),
    val momento: Momento? = null,
) {
    fun con(cambio: Cambio): Cuenta = tras(cambio).let { despues ->
        despues.copy(jugadores = despues.jugadores.mapIndexed { i, n -> n.sinLoContestado(jugadores[i]) })
    }

    private fun tras(cambio: Cambio): Cuenta = when (cambio) {
        is Ajuste -> cambiar(cambio.jugador) { it.con(cambio) }
        is Turno -> copy(jugadores = jugadores.map { it.copy(mana = SIN_MANA, recursos = it.recursos - Contador.TORMENTA) })
        is Molida -> cambiar(cambio.jugador) {
            it.copy(vida = it.vida - cambio.noTierras, radiacion = it.radiacion - cambio.noTierras)
        }
        is Marcado -> cambiar(cambio.jugador) { it.copy(marca = cambio.marca) }
        is Elegido -> cambiar(cambio.jugador) { it.con(cambio) }
        is Vaciado -> cambiar(cambio.jugador) { it.copy(mana = SIN_MANA) }
        is Tomado -> copy(titulos = titulos + (cambio.titulo to cambio.jugador))
        is CadaRival -> copy(jugadores = jugadores.mapIndexed { i, n -> n.copy(vida = n.vida + cambio.para(i)) })
        is CambioDeMomento -> copy(momento = cambio.momento)
        is Tirada, is Deshacer -> this
    }

    private fun cambiar(i: Int, como: (Numeros) -> Numeros) =
        copy(jugadores = jugadores.mapIndexed { j, n -> if (j == i) como(n) else n })

    fun estado(): Estado {
        val calculados = jugadores.map { n ->
            EstadoJugador(
                n.vida, n.veneno, n.radiacion, n.lanzamientos, n.dano,
                grieta(n.vida, config.vidas), n.marca, n.motivo(), n.elegidos, n.mana, n.recursos,
            )
        }
        return Estado(calculados, titulos.mapValues { (_, quien) -> quien.takeIf { calculados[it].causa == null } }, momento)
    }
}

private fun Numeros.con(a: Ajuste): Numeros = when (a.contador) {
    Contador.VIDA -> copy(vida = vida + a.cantidad)
    Contador.COMANDANTE -> copy(vida = vida - a.cantidad, dano = dano.sumar(a))
    Contador.IMPUESTO -> copy(lanzamientos = lanzamientos + a.cantidad)
    // Las partidas de antes de los tres puntos no guardaban la elección: haberlo tocado ya cuenta.
    else -> aLaVista(a.contador).sumar(a)
}

private fun Numeros.con(e: Elegido): Numeros = when {
    !e.si -> copy(elegidos = elegidos - e.contador)
    e.contador == Contador.MANA -> aLaVista(e.contador)
    else -> aLaVista(e.contador).sumar(Ajuste(e.id, e.hora, e.jugador, e.contador, 1))
}

private fun Numeros.aLaVista(contador: Contador) =
    if (contador in elegidos) this else copy(elegidos = elegidos + contador)

private fun Numeros.sumar(a: Ajuste) = when (a.contador) {
    Contador.VENENO -> copy(veneno = veneno + a.cantidad)
    Contador.RADIACION -> copy(radiacion = radiacion + a.cantidad)
    Contador.MANA -> copy(mana = mana.sumar(a))
    else -> copy(recursos = recursos + (a.contador to (recursos[a.contador] ?: 0) + a.cantidad))
}

private fun List<Int>.sumar(a: Ajuste) = mapIndexed { i, n -> if (i == a.origen) n + a.cantidad else n }

/** Lo que se contestó vale mientras dure el motivo: a quien se recupera se le vuelve a preguntar si cae otra vez. */
private fun Numeros.sinLoContestado(antes: Numeros): Numeros =
    if (marca != Marca.SALE && antes.motivo() != null && motivo() == null) copy(marca = null) else this

private fun Numeros.motivo(): Causa? = when {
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
