package com.mesamagic.contador

import androidx.lifecycle.ViewModel
import com.mesamagic.contador.cartas.Candidato
import com.mesamagic.contador.cartas.Ilustraciones
import com.mesamagic.contador.cartas.MIN_LETRAS
import com.mesamagic.contador.cartas.Scryfall
import com.mesamagic.contador.cartas.palabras
import com.mesamagic.contador.guardado.Ajustes
import com.mesamagic.contador.guardado.Almacen
import com.mesamagic.contador.juego.Azar
import com.mesamagic.contador.juego.Config
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Formato
import com.mesamagic.contador.juego.Gana
import com.mesamagic.contador.juego.Jugador
import com.mesamagic.contador.juego.Marca
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.Reciente
import com.mesamagic.contador.juego.Titulo
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.cambiarMomento
import com.mesamagic.contador.juego.con
import com.mesamagic.contador.juego.deshacer
import com.mesamagic.contador.juego.elegir
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.marcar
import com.mesamagic.contador.juego.moler
import com.mesamagic.contador.juego.pasarTurno
import com.mesamagic.contador.juego.quitar
import com.mesamagic.contador.juego.quitarACadaRival
import com.mesamagic.contador.juego.tieneComandante
import com.mesamagic.contador.juego.tirar
import com.mesamagic.contador.juego.tomar
import com.mesamagic.contador.juego.vaciarMana
import com.mesamagic.contador.juego.vidasIniciales
import com.mesamagic.contador.juego.vigentes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.random.Random

const val MAX_JUGADORES = 6
const val PASO_VIDAS = 5

/** Lo que se espera sin que nadie escriba antes de buscar. */
private const val PAUSA_MS = 350L

enum class Pantalla { MESA, NUEVA, HISTORIAL }

/** Lo que se está eligiendo en «Nueva partida». [empieza] nulo: se sortea. */
data class Borrador(
    val formato: Formato = Formato.COMMANDER,
    val vidas: Int = Formato.COMMANDER.vidas,
    val n: Int = 4,
    val jugadores: List<Jugador> = List(MAX_JUGADORES) { Jugador() },
    val empieza: Int? = null,
)

/** Con [RECIENTES] no se busca: se enseñan los jugados hace poco. */
enum class Fase { RECIENTES, BUSCANDO, HECHA, SIN_RED }

/** Los comandantes que casan con lo que ha escrito [jugador]. Mientras busca, siguen los de antes. */
data class Busqueda(
    val jugador: Int,
    val texto: String,
    val fase: Fase = Fase.BUSCANDO,
    val candidatos: List<Candidato> = emptyList(),
)

data class Ui(
    val partida: Partida?,
    val pantalla: Pantalla,
    val borrador: Borrador,
    val hayAnterior: Boolean,
    val confirmar: Boolean = false,
    val sinGuardar: Boolean = false,
    val ilustraciones: Boolean = true,
    val vertical: Boolean = true,
    val haciaAbajo: Boolean = false,
    val busqueda: Busqueda? = null,
    val recientes: List<Reciente> = emptyList(),
)

/** [disco] debe ejecutar de una en una: el orden entre guardar y archivar importa. */
class MesaViewModel(
    private val almacen: Almacen,
    private val reloj: () -> Long,
    private val azar: Random,
    disco: CoroutineDispatcher,
    private val scryfall: Scryfall,
    val ilustraciones: Ilustraciones,
) : ViewModel() {
    // No se cancela al cerrar la pantalla: lo último que se tocó tiene que llegar al disco.
    private val disco = CoroutineScope(SupervisorJob() + disco)
    private var guardada: Partida? = null
    private var buscando: Job? = null

    /** La que hay que apartar antes de escribir la nueva encima. Solo se usa desde el disco, igual que [guardada]. */
    private var porArchivar: Partida? = null
    private val _ui: MutableStateFlow<Ui>
    val ui: StateFlow<Ui>

    init {
        val partida = almacen.leer()
        val ajustes = almacen.leerAjustes()
        guardada = partida
        _ui = MutableStateFlow(
            Ui(
                partida = partida,
                pantalla = if (partida == null) Pantalla.NUEVA else Pantalla.MESA,
                borrador = partida?.config?.borrador() ?: Borrador(),
                hayAnterior = almacen.hayAnterior(),
                ilustraciones = ajustes.ilustraciones,
                vertical = ajustes.vertical,
                haciaAbajo = ajustes.haciaAbajo,
                recientes = almacen.leerRecientes(),
            ),
        )
        ui = _ui.asStateFlow()
    }

    fun ahora(): Long = reloj()

    fun tocar(jugador: Int, contador: Contador, cantidad: Int, origen: Int? = null) =
        cambiar { it.ajustar(jugador, contador, cantidad, reloj(), origen) }

    fun elegir(jugador: Int, contador: Contador) = cambiar { it.elegir(jugador, contador, reloj()) }

    fun quitar(jugador: Int, contador: Contador) = cambiar { it.quitar(jugador, contador, reloj()) }

    fun vaciarMana(jugador: Int) = cambiar { it.vaciarMana(jugador, reloj()) }

    fun pasarTurno() = cambiar { it.pasarTurno(reloj()) }

    fun moler(noTierras: Int) = cambiar { it.moler(noTierras.coerceAtMost(it.estado().muele), reloj()) }

    fun marcar(jugador: Int, marca: Marca?) = cambiar { it.marcar(jugador, marca, reloj()) }

    fun tomar(jugador: Int, titulo: Titulo) = cambiar { it.tomar(jugador, titulo, reloj()) }

    fun quitarACadaRival(jugador: Int, cantidad: Int, gana: Gana) =
        cambiar { it.quitarACadaRival(jugador, cantidad, gana, reloj()) }

    fun cambiarMomento() = cambiar { it.cambiarMomento(reloj()) }

    fun tirar(que: Azar) = cambiar { it.tirar(que, azar, reloj()) }

    fun deshacer() = cambiar { it.deshacer(reloj()) }

    fun ir(pantalla: Pantalla) {
        _ui.update { if (it.partida == null) it else it.copy(pantalla = pantalla, confirmar = false, busqueda = null) }
    }

    fun editar(borrador: Borrador) = _ui.update {
        val cambiaMesa = borrador.formato != it.borrador.formato || borrador.n != it.borrador.n
        it.copy(
            borrador = borrador.copy(
                vidas = if (cambiaMesa) borrador.formato.vidasIniciales(borrador.n) else borrador.vidas.coerceAtLeast(PASO_VIDAS),
                empieza = borrador.empieza?.takeIf { i -> i < borrador.n },
            ),
            busqueda = it.busqueda?.takeIf { b -> borrador.formato.tieneComandante && b.jugador < borrador.n },
        )
    }

    /** Si ya no es el nombre de la carta elegida, su ilustración se quita. Los espacios los añade el teclado. */
    fun escribirComandante(jugador: Int, texto: String) {
        val antes = _ui.value.borrador.jugadores[jugador]
        if (texto == antes.comandante) return
        val sigue = texto.trim().equals(antes.comandante.trim(), ignoreCase = true)
        poner(jugador, antes.copy(comandante = texto, arte = antes.arte.takeIf { sigue }))
        buscarComandante(jugador)
    }

    /** Busca lo que hay escrito en su campo. Si ya ha elegido carta o casi no ha escrito, enseña los jugados hace poco. */
    fun buscarComandante(jugador: Int) {
        buscando?.cancel()
        val suyo = _ui.value.borrador.jugadores[jugador]
        val texto = suyo.comandante
        val poco = suyo.arte != null || palabras(texto).length < MIN_LETRAS
        if (poco || !_ui.value.ilustraciones) {
            _ui.update { it.copy(busqueda = if (poco && it.recientes.isNotEmpty()) Busqueda(jugador, texto, Fase.RECIENTES) else null) }
            return
        }
        _ui.update {
            val deAntes = it.busqueda?.takeIf { b -> b.jugador == jugador }?.candidatos.orEmpty()
            it.copy(busqueda = Busqueda(jugador, texto, candidatos = deAntes))
        }
        buscando = disco.launch {
            delay(PAUSA_MS)
            val (fase, candidatos) = try {
                Fase.HECHA to scryfall.buscar(texto)
            } catch (_: IOException) {
                Fase.SIN_RED to emptyList()
            }
            // Puede llegar tarde: solo vale si aún se busca lo mismo.
            _ui.update {
                val b = it.busqueda
                if (b?.jugador != jugador || b.texto != texto) it
                else it.copy(busqueda = b.copy(fase = fase, candidatos = candidatos))
            }
        }
    }

    fun elegir(jugador: Int, candidato: Candidato) = elegir(jugador, Reciente(candidato.nombre, candidato.arte))

    fun elegir(jugador: Int, reciente: Reciente) {
        poner(jugador, _ui.value.borrador.jugadores[jugador].copy(comandante = reciente.comandante, arte = reciente.arte))
        dejarDeBuscar()
    }

    fun dejarDeBuscar() {
        buscando?.cancel()
        _ui.update { it.copy(busqueda = null) }
    }

    fun ponerIlustraciones(si: Boolean) {
        if (!si) dejarDeBuscar()
        _ui.update { it.copy(ilustraciones = si) }
        guardarAjustes()
    }

    /**
     * La mesa de dos pasa de vertical a tener a los dos de lado a lado; la de más, de dos filas enfrentadas a mirar todos
     * hacia abajo. O al revés.
     */
    fun girarMesa() {
        _ui.update { if (it.partida?.config?.jugadores?.size == 2) it.copy(vertical = !it.vertical) else it.copy(haciaAbajo = !it.haciaAbajo) }
        guardarAjustes()
    }

    private fun guardarAjustes() {
        val ajustes = _ui.value.run { Ajustes(ilustraciones, vertical, haciaAbajo) }
        enDisco { almacen.guardarAjustes(ajustes) }
    }

    private fun poner(jugador: Int, como: Jugador) = _ui.update {
        val jugadores = it.borrador.jugadores.mapIndexed { i, j -> if (i == jugador) como else j }
        it.copy(borrador = it.borrador.copy(jugadores = jugadores))
    }

    fun empezar() {
        val enCurso = _ui.value.partida?.let { it.vigentes().isNotEmpty() && !it.estado().terminada } ?: false
        if (enCurso) _ui.update { it.copy(confirmar = true) } else confirmarEmpezar()
    }

    fun cancelarEmpezar() = _ui.update { it.copy(confirmar = false) }

    fun confirmarEmpezar() {
        dejarDeBuscar()
        val vieja = _ui.value.partida?.takeIf { it.vigentes().isNotEmpty() }
        if (vieja != null) enDisco {
            porArchivar = vieja
            archivarPendiente()
        }
        _ui.update {
            val partida = Partida(it.borrador.config())
            it.copy(
                partida = partida,
                recientes = it.recientes.con(partida.config),
                pantalla = Pantalla.MESA,
                borrador = it.borrador.copy(empieza = null),
                hayAnterior = it.hayAnterior || vieja != null,
                confirmar = false,
            )
        }
        val recientes = _ui.value.recientes
        enDisco { almacen.guardarRecientes(recientes) }
        guardar()
    }

    fun recuperarAnterior() = enDisco {
        archivarPendiente()
        val recuperada = almacen.recuperarAnterior()
        if (recuperada != null) guardada = recuperada
        _ui.update {
            it.copy(
                busqueda = null,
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
            if (formato.tieneComandante) Jugador(it.nombre.trim(), it.comandante.trim(), it.arte) else Jugador(it.nombre.trim())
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
