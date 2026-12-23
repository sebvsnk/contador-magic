package com.mesamagic.contador.arbitro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Lo más que se escucha de una vez, y lo que se espera al dictado después de pedirle que acabe. */
private const val MAX_ESCUCHA_MS = 60_000L
private const val ESPERA_FINAL_MS = 4_000L
private const val PAUSA_BUSCAR_MS = 200L

enum class Paso {
    /** Falta descargar el reglamento y las cartas. */
    DATOS,
    OIR,

    /** No se puede dictar sin internet: hay que elegir qué hacer. */
    SIN_VOZ,
    ESCRIBIR,
    PENSAR,
    RESPUESTA,
    BUSCAR,
}

/** [edicion] y [cartas] de lo descargado. [cargando]: aún se está abriendo. [avance], de 0 a 1 mientras se descarga. */
data class Datos(
    val edicion: String? = null,
    val cartas: Int = 0,
    val cargando: Boolean = false,
    val avance: Float? = null,
    val fallo: Boolean = false,
) {
    val hay get() = edicion != null && cartas > 0
}

data class ReglaAbierta(val cita: Cita, val texto: String?)

data class UiArbitro(
    val abierto: Boolean = false,
    val paso: Paso = Paso.OIR,
    /** Está averiguando si el dictado sabe español. */
    val preparando: Boolean = false,
    val escuchando: Boolean = false,
    val conInternet: Boolean = false,
    /** Lo oído o escrito hasta ahora. */
    val texto: String = "",
    val entendido: List<String> = emptyList(),
    val aviso: String? = null,
    val oido: Oido? = null,
    val respuesta: Respuesta? = null,
    /** La carta o la palabra que se está corrigiendo. */
    val corrigiendo: Int? = null,
    val regla: ReglaAbierta? = null,
    val encontradas: List<Cita> = emptyList(),
    val leyendo: Boolean = false,
    val girado: Boolean = false,
    val pidePermiso: Boolean = false,
    val datos: Datos = Datos(),
) {
    /** Hace falta el teclado, que sale siempre con la tablet en horizontal. */
    val escribe get() = abierto && (paso == Paso.ESCRIBIR || paso == Paso.BUSCAR)
}

/**
 * [fondo] debe ejecutar de una en una lo que toca la [biblioteca]. [calculo] es donde se contesta, para poder preguntar
 * mientras se descarga. [conWifi] dice si la conexión no cobra por lo que se baja.
 */
class ArbitroViewModel(
    crear: () -> Arbitro,
    private val biblioteca: Biblioteca,
    private val dictado: Dictado,
    private val lectura: Lectura,
    private val claude: Claude,
    carpeta: File,
    private val conWifi: () -> Boolean,
    private val fondo: CoroutineDispatcher,
    private val calculo: CoroutineDispatcher,
) : ViewModel() {
    private val arbitro by lazy(crear)

    /** Si existe, la persona aceptó dictar con internet. */
    private val vozPorInternet = File(carpeta, "voz-por-internet")
    private val _ui = MutableStateFlow(UiArbitro())
    val ui: StateFlow<UiArbitro> = _ui.asStateFlow()
    private val _nivel = MutableStateFlow(0f)

    /** El volumen de lo que se oye. Va aparte porque cambia muchas veces por segundo. */
    val nivel: StateFlow<Float> = _nivel.asStateFlow()

    private var cerca = emptySet<String>()
    private var pistas = emptyList<String>()
    private var cambios = emptyMap<Int, Int?>()
    private var cargado = false
    private var falta = false
    private var masTarde = false
    private var bajando: Job? = null
    private var entendiendo: Job? = null
    private var pensando: Job? = null
    private var limite: Job? = null

    init {
        viewModelScope.launch { falta = withContext(fondo) { biblioteca.falta() } }
    }

    /** [cerca]: los nombres de los comandantes de la partida, que es más probable que se digan. */
    fun abrir(cerca: Set<String>) {
        if (_ui.value.abierto) return
        this.cerca = cerca
        _ui.update { UiArbitro(abierto = true, oido = it.oido, datos = it.datos) }
        cargar()
        if (falta && !masTarde && !_ui.value.datos.hay) _ui.update { it.copy(paso = Paso.DATOS) } else preguntar()
    }

    fun cerrar() {
        parar()
        pensando?.cancel()
        _ui.update { UiArbitro(oido = it.oido, datos = it.datos) }
    }

    /** Al salir de la app se deja de escuchar y de leer, pero no se cierra nada. */
    fun parar() {
        dejarDeOir()
        lectura.callar()
        _ui.update { it.copy(leyendo = false) }
    }

    // --- Preguntar ---

    fun preguntar() {
        parar()
        cambios = emptyMap()
        _ui.update {
            it.copy(
                paso = Paso.OIR, texto = "", entendido = emptyList(), aviso = null, respuesta = null, regla = null,
                corrigiendo = null, encontradas = emptyList(), pidePermiso = !dictado.permitido,
            )
        }
        if (dictado.permitido) escuchar()
    }

    fun permiso(concedido: Boolean) {
        if (!_ui.value.pidePermiso) return
        _ui.update { it.copy(pidePermiso = false) }
        if (concedido) escuchar() else escribir("Sin permiso para el micrófono. Puedes escribirla.")
    }

    private fun escuchar() {
        val oido = _ui.value.oido
        when {
            oido == Oido.LISTO -> oir(conInternet = false)
            // El español puede haberse descargado desde la última vez.
            oido == null || oido == Oido.DESCARGANDO || oido == Oido.DESCARGABLE -> {
                _ui.update { it.copy(preparando = true) }
                dictado.mirar { nuevo ->
                    _ui.update { it.copy(oido = nuevo, preparando = false) }
                    if (_ui.value.run { abierto && paso == Paso.OIR && !escuchando }) {
                        if (nuevo == Oido.LISTO) oir(conInternet = false) else sinVoz(nuevo)
                    }
                }
            }
            else -> sinVoz(oido)
        }
    }

    private fun sinVoz(oido: Oido) {
        if (oido != Oido.NINGUNO && vozPorInternet.exists()) oir(conInternet = true)
        else _ui.update { it.copy(paso = Paso.SIN_VOZ) }
    }

    private fun oir(conInternet: Boolean) {
        _ui.update { it.copy(paso = Paso.OIR, escuchando = true, conInternet = conInternet, aviso = null) }
        dictado.escuchar(conInternet, cerca.toList() + pistas, object : Oyente {
            override fun oye(texto: String) {
                if (!_ui.value.escuchando) return
                _ui.update { it.copy(texto = texto) }
                entender(texto)
            }

            override fun nivel(cuanto: Float) {
                _nivel.value = cuanto
            }

            override fun acaba(texto: String, fallo: Fallo?) {
                if (!_ui.value.escuchando) return
                dejarDeOir()
                when {
                    texto.isNotBlank() -> responder(texto)
                    fallo == Fallo.SIN_IDIOMA && !conInternet -> _ui.update { it.copy(oido = Oido.DESCARGABLE, paso = Paso.SIN_VOZ) }
                    else -> _ui.update { it.copy(aviso = (fallo ?: Fallo.NADA).aviso) }
                }
            }
        })
        limite = viewModelScope.launch {
            delay(MAX_ESCUCHA_MS)
            terminar()
        }
    }

    /** «He terminado». */
    fun terminar() {
        if (!_ui.value.escuchando) return
        dictado.terminar()
        limite?.cancel()
        // Hay dictados que se quedan sin contestar.
        limite = viewModelScope.launch {
            delay(ESPERA_FINAL_MS)
            val texto = _ui.value.texto
            dejarDeOir()
            if (texto.isBlank()) _ui.update { it.copy(aviso = Fallo.NADA.aviso) } else responder(texto)
        }
    }

    private fun dejarDeOir() {
        limite?.cancel()
        dictado.soltar()
        _nivel.value = 0f
        _ui.update { it.copy(preparando = false, escuchando = false) }
    }

    /** Pide a Android el dictado en español, para la próxima vez. */
    fun bajarVoz() {
        dictado.bajar()
        _ui.update { it.copy(oido = Oido.DESCARGANDO) }
    }

    fun dictarConInternet() {
        viewModelScope.launch(fondo) {
            try {
                vozPorInternet.parentFile?.mkdirs()
                vozPorInternet.createNewFile()
            } catch (_: IOException) {
                // Se volverá a preguntar.
            }
        }
        oir(conInternet = true)
    }

    /** Vuelve a preguntar cómo dictar. */
    fun dejarInternet() {
        dejarDeOir()
        viewModelScope.launch(fondo) { vozPorInternet.delete() }
        _ui.update { it.copy(paso = Paso.SIN_VOZ, conInternet = false) }
    }

    fun escribir(aviso: String? = null) {
        val texto = _ui.value.run { if (paso == Paso.RESPUESTA) respuesta?.pregunta.orEmpty() else texto }
        parar()
        cambios = emptyMap()
        _ui.update { it.copy(paso = Paso.ESCRIBIR, texto = texto, aviso = aviso, respuesta = null, regla = null, corrigiendo = null, pidePermiso = false) }
        entender(texto)
    }

    fun cambiarTexto(texto: String) {
        if (texto == _ui.value.texto) return
        _ui.update { it.copy(texto = texto) }
        entender(texto)
    }

    private fun entender(texto: String) {
        entendiendo?.cancel()
        entendiendo = viewModelScope.launch {
            val entendido = withContext(calculo) { arbitro.entender(texto, cerca) }
            _ui.update { if (it.texto == texto) it.copy(entendido = entendido) else it }
        }
    }

    // --- Contestar ---

    fun responder(texto: String) {
        if (texto.isBlank()) return
        cambios = emptyMap()
        _ui.update { it.copy(texto = texto) }
        contestar(texto.trim())
    }

    private fun contestar(pregunta: String) {
        val con = cambios
        lectura.callar()
        _ui.update { it.copy(paso = Paso.PENSAR, corrigiendo = null, regla = null, leyendo = false, aviso = null) }
        pensando?.cancel()
        pensando = viewModelScope.launch {
            val respuesta = withContext(calculo) { arbitro.responder(pregunta, cerca, con) }
            _ui.update { it.copy(paso = Paso.RESPUESTA, respuesta = respuesta) }
        }
    }

    fun elegir(cual: Encontrada) {
        val respuesta = _ui.value.respuesta ?: return
        lectura.callar()
        viewModelScope.launch {
            val nueva = withContext(calculo) { arbitro.elegir(respuesta, cual) }
            _ui.update { it.copy(respuesta = nueva, regla = null, corrigiendo = null, leyendo = false, aviso = null) }
        }
    }

    /** Abre o cierra las opciones para lo que se entendió en la palabra [donde]. */
    fun corregir(donde: Int?) = _ui.update { it.copy(corrigiendo = donde.takeIf { d -> d != it.corrigiendo }, regla = null) }

    /** En la palabra [donde] está la carta [cual], o ninguna si es nulo. */
    fun esLaCarta(donde: Int, cual: Int?) {
        val pregunta = _ui.value.respuesta?.pregunta ?: return
        cambios = cambios + (donde to cual)
        contestar(pregunta)
    }

    // --- Lo demás de la respuesta ---

    fun verRegla(cita: Cita?) {
        if (cita == null || cita.numero == _ui.value.regla?.cita?.numero) return _ui.update { it.copy(regla = null) }
        viewModelScope.launch {
            val texto = withContext(calculo) { arbitro.regla(cita) }
            _ui.update { it.copy(regla = ReglaAbierta(cita, texto), corrigiendo = null) }
        }
    }

    fun leer() {
        val r = _ui.value.respuesta ?: return
        if (_ui.value.leyendo) {
            lectura.callar()
            return _ui.update { it.copy(leyendo = false) }
        }
        _ui.update { it.copy(leyendo = true) }
        lectura.leer(paraLeer((listOf(r.titular) + r.pasos + listOfNotNull(r.nota)).joinToString("\n"))) {
            _ui.update { it.copy(leyendo = false) }
        }
    }

    /** La hoja se queda como está, para cuando se vuelva. */
    fun preguntarAClaude() {
        val respuesta = _ui.value.respuesta ?: return
        val aviso = when (claude.preguntar(paraClaude(respuesta))) {
            Salida.APP -> "Se ha abierto Claude. Si no sale la pregunta, pégala: está copiada."
            Salida.WEB -> "No está la app de Claude: se ha abierto su web. Pega allí la pregunta, que está copiada."
            Salida.NADA -> "No se ha podido abrir Claude. La pregunta está copiada."
        }
        _ui.update { it.copy(aviso = aviso) }
    }

    fun girar() = _ui.update { it.copy(girado = !it.girado) }

    fun irABuscar() {
        parar()
        _ui.update { it.copy(paso = Paso.BUSCAR, regla = null, corrigiendo = null, encontradas = emptyList(), pidePermiso = false) }
    }

    fun buscar(texto: String) {
        entendiendo?.cancel()
        entendiendo = viewModelScope.launch {
            delay(PAUSA_BUSCAR_MS)
            val encontradas = withContext(calculo) { arbitro.buscarEnReglas(texto) }
            _ui.update { it.copy(encontradas = encontradas, regla = null) }
        }
    }

    /** Del buscador se vuelve a la respuesta que había, si había. Falso si no hay a dónde volver. */
    fun volver(): Boolean {
        val ui = _ui.value
        when {
            ui.regla != null -> verRegla(null)
            ui.corrigiendo != null -> corregir(null)
            ui.paso == Paso.BUSCAR && ui.respuesta != null -> _ui.update { it.copy(paso = Paso.RESPUESTA) }
            else -> return false
        }
        return true
    }

    // --- Reglas y cartas ---

    private fun cargar() {
        if (cargado) return
        cargado = true
        _ui.update { it.copy(datos = it.datos.copy(cargando = !falta)) }
        viewModelScope.launch {
            val hay = withContext(fondo) { biblioteca.abrir() }
            usar(hay)
            if (hay.completo && conWifi() && withContext(fondo) { biblioteca.tocaMirar() }) bajar(todo = false, callando = true)
        }
    }

    fun masTarde() {
        masTarde = true
        preguntar()
    }

    /** [callando]: no la ha pedido nadie, así que si falla no se dice. */
    fun bajar(todo: Boolean = true, callando: Boolean = false) {
        if (bajando?.isActive == true) return
        _ui.update { it.copy(datos = it.datos.copy(avance = 0f, fallo = false)) }
        bajando = viewModelScope.launch {
            val fallo = try {
                val nuevo = withContext(fondo) {
                    biblioteca.actualizar(todo) { avance ->
                        ensureActive()
                        _ui.update { it.copy(datos = it.datos.copy(avance = avance)) }
                    }
                }
                usar(nuevo)
                false
            } catch (_: IOException) {
                true
            }
            _ui.update { it.copy(datos = it.datos.copy(avance = null, fallo = fallo && !callando)) }
        }
    }

    /** Solo cambia lo que viene en [hay]. */
    private suspend fun usar(hay: Biblioteca.Contenido) {
        withContext(calculo) {
            hay.reglas?.let { arbitro.reglas = it }
            hay.fichero?.let { arbitro.baraja = Baraja(it, arbitro.lexico) }
            pistas = arbitro.pistas()
        }
        _ui.update {
            it.copy(
                datos = it.datos.copy(
                    edicion = hay.reglas?.edicion ?: it.datos.edicion, cartas = hay.fichero?.entradas?.size ?: it.datos.cartas, cargando = false,
                ),
            )
        }
        if (_ui.value.datos.hay) falta = false
        // Lo que se dijo mientras se cargaban las cartas se entiende ahora mejor.
        _ui.value.run { if (abierto && texto.isNotBlank() && (paso == Paso.OIR || paso == Paso.ESCRIBIR)) entender(texto) }
    }

    override fun onCleared() {
        dictado.soltar()
        lectura.soltar()
    }
}
