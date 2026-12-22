package com.mesamagic.contador

import androidx.lifecycle.ViewModel
import com.mesamagic.contador.guardado.Almacen
import com.mesamagic.contador.juego.Config
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Formato
import com.mesamagic.contador.juego.Jugador
import com.mesamagic.contador.juego.Marca
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.deshacer
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.marcar
import com.mesamagic.contador.juego.moler
import com.mesamagic.contador.juego.pasarTurno
import com.mesamagic.contador.juego.tieneComandante
import com.mesamagic.contador.juego.vidasIniciales
import com.mesamagic.contador.juego.vigentes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.random.Random

const val MAX_JUGADORES = 6
const val PASO_VIDAS = 5

enum class Pantalla { MESA, NUEVA, HISTORIAL }

/** Lo que se está eligiendo en «Nueva partida». [empieza] nulo: se sortea. */
data class Borrador(
    val formato: Formato = Formato.COMMANDER,
    val vidas: Int = Formato.COMMANDER.vidas,
    val n: Int = 4,
    val jugadores: List<Jugador> = List(MAX_JUGADORES) { Jugador() },
    val empieza: Int? = null,
)

data class Ui(
    val partida: Partida?,
    val pantalla: Pantalla,
    val borrador: Borrador,
    val hayAnterior: Boolean,
    val confirmar: Boolean = false,
    val sinGuardar: Boolean = false,
)

/** [disco] debe ejecutar de una en una: el orden entre guardar y archivar importa. */
class MesaViewModel(
    private val almacen: Almacen,
    private val reloj: () -> Long,
    private val azar: Random,
    disco: CoroutineDispatcher,
) : ViewModel() {
    // No se cancela al cerrar la pantalla: lo último que se tocó tiene que llegar al disco.
    private val disco = CoroutineScope(SupervisorJob() + disco)
    private var guardada: Partida? = null

    /** La que hay que apartar antes de escribir la nueva encima. Solo se usa desde el disco, igual que [guardada]. */
    private var porArchivar: Partida? = null
    private val _ui: MutableStateFlow<Ui>
    val ui: StateFlow<Ui>

    init {
        val partida = almacen.leer()
        guardada = partida
        _ui = MutableStateFlow(
            Ui(
                partida = partida,
                pantalla = if (partida == null) Pantalla.NUEVA else Pantalla.MESA,
                borrador = partida?.config?.borrador() ?: Borrador(),
                hayAnterior = almacen.hayAnterior(),
            ),
        )
        ui = _ui.asStateFlow()
    }

    fun ahora(): Long = reloj()

    fun tocar(jugador: Int, contador: Contador, cantidad: Int, origen: Int? = null) =
        cambiar { it.ajustar(jugador, contador, cantidad, reloj(), origen) }

    fun pasarTurno() = cambiar { it.pasarTurno(reloj()) }

    fun moler(noTierras: Int) = cambiar { it.moler(noTierras.coerceAtMost(it.estado().muele), reloj()) }

    fun marcar(jugador: Int, marca: Marca?) = cambiar { it.marcar(jugador, marca, reloj()) }

    fun deshacer() = cambiar { it.deshacer(reloj()) }

    fun ir(pantalla: Pantalla) {
        _ui.update { if (it.partida == null) it else it.copy(pantalla = pantalla, confirmar = false) }
    }

    fun editar(borrador: Borrador) = _ui.update {
        val cambiaMesa = borrador.formato != it.borrador.formato || borrador.n != it.borrador.n
        it.copy(
            borrador = borrador.copy(
                vidas = if (cambiaMesa) borrador.formato.vidasIniciales(borrador.n) else borrador.vidas.coerceAtLeast(PASO_VIDAS),
                empieza = borrador.empieza?.takeIf { i -> i < borrador.n },
            ),
        )
    }

    fun empezar() {
        val enCurso = _ui.value.partida?.let { it.vigentes().isNotEmpty() && !it.estado().terminada } ?: false
        if (enCurso) _ui.update { it.copy(confirmar = true) } else confirmarEmpezar()
    }

    fun cancelarEmpezar() = _ui.update { it.copy(confirmar = false) }

    fun confirmarEmpezar() {
        val vieja = _ui.value.partida?.takeIf { it.vigentes().isNotEmpty() }
        if (vieja != null) enDisco {
            porArchivar = vieja
            archivarPendiente()
        }
        _ui.update {
            it.copy(
                partida = Partida(it.borrador.config()),
                pantalla = Pantalla.MESA,
                borrador = it.borrador.copy(empieza = null),
                hayAnterior = it.hayAnterior || vieja != null,
                confirmar = false,
            )
        }
        guardar()
    }

    fun recuperarAnterior() = enDisco {
        archivarPendiente()
        val recuperada = almacen.recuperarAnterior()
        if (recuperada != null) guardada = recuperada
        _ui.update {
            it.copy(
                partida = recuperada ?: it.partida,
                pantalla = if (recuperada != null) Pantalla.MESA else it.pantalla,
                borrador = recuperada?.config?.borrador() ?: it.borrador,
                hayAnterior = almacen.hayAnterior(),
            )
        }
    }

    private fun cambiar(como: (Partida) -> Partida) {
        _ui.update { it.copy(partida = it.partida?.let(como)) }
        guardar()
    }

    /** Se pide tras cada toque; si llegan varios seguidos, el primero escribe ya lo último y los demás no hacen nada. */
    private fun guardar() = enDisco {
        archivarPendiente()
        val partida = _ui.value.partida
        if (partida != null && partida != guardada) {
            almacen.guardar(partida)
            guardada = partida
        }
    }

    /** Si falla, se vuelve a intentar con el siguiente toque, y hasta entonces la nueva no se escribe encima. */
    private fun archivarPendiente() {
        val vieja = porArchivar ?: return
        // Puede tener toques sin escribir: los guardados pendientes ya verán la partida nueva.
        if (vieja != guardada) {
            almacen.guardar(vieja)
            guardada = vieja
        }
        almacen.archivar()
        guardada = null
        porArchivar = null
    }

    private fun enDisco(que: () -> Unit) {
        disco.launch {
            val fallo = try {
                que()
                false
            } catch (_: IOException) {
                true
            }
            if (_ui.value.sinGuardar != fallo) _ui.update { it.copy(sinGuardar = fallo) }
        }
    }

    private fun Borrador.config() = Config(
        formato = formato,
        vidas = vidas,
        jugadores = jugadores.take(n).map {
            Jugador(it.nombre.trim(), if (formato.tieneComandante) it.comandante.trim() else "")
        },
        empieza = empieza ?: azar.nextInt(n),
    )
}

private fun Config.borrador() = Borrador(
    formato = formato,
    vidas = vidas,
    n = jugadores.size,
    jugadores = List(MAX_JUGADORES) { jugadores.getOrElse(it) { Jugador() } },
)
