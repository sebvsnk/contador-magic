package com.mesamagic.contador

import android.Manifest
import android.net.ConnectivityManager
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mesamagic.contador.arbitro.Arbitro
import com.mesamagic.contador.arbitro.ArbitroViewModel
import com.mesamagic.contador.arbitro.Biblioteca
import com.mesamagic.contador.arbitro.ClaudeAndroid
import com.mesamagic.contador.arbitro.DictadoAndroid
import com.mesamagic.contador.arbitro.LecturaAndroid
import com.mesamagic.contador.cartas.Ilustraciones
import com.mesamagic.contador.cartas.Internet
import com.mesamagic.contador.cartas.Scryfall
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.guardado.Almacen
import com.mesamagic.contador.juego.Config
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.mesa.CAMARA
import com.mesamagic.contador.mesa.FONDO_LISO
import com.mesamagic.contador.mesa.Galeria
import com.mesamagic.contador.mesa.Mesa
import com.mesamagic.contador.mesa.Nueva
import com.mesamagic.contador.mesa.PlacaArbitro
import com.mesamagic.contador.mesa.Portada
import com.mesamagic.contador.mesa.Registro
import com.mesamagic.contador.mesa.SALIDA_MS
import com.mesamagic.contador.mesa.TELON_MS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import java.io.File
import java.util.concurrent.Executors
import kotlin.random.Random

const val ANCHO = 1280
const val ALTO = 800

class MainActivity : ComponentActivity() {
    private val vm by viewModels<MesaViewModel> {
        viewModelFactory {
            initializer {
                MesaViewModel(
                    Almacen(applicationContext.filesDir),
                    System::currentTimeMillis,
                    Random.Default,
                    Dispatchers.IO.limitedParallelism(1),
                    Scryfall(Internet, Dispatchers.IO, SystemClock::elapsedRealtime),
                    Ilustraciones(
                        elegidas = File(applicationContext.filesDir, "ilustraciones"),
                        vistas = File(applicationContext.cacheDir, "miniaturas"),
                        Internet,
                        Dispatchers.IO,
                    ),
                )
            }
        }
    }

    private val arbitro by viewModels<ArbitroViewModel> {
        viewModelFactory {
            initializer {
                val app = applicationContext
                val carpeta = File(app.filesDir, "arbitro")
                // Preparar las cartas cuesta un rato: con poca prioridad, la mesa no va a tirones.
                val fondo = Executors.newSingleThreadExecutor { tarea ->
                    Thread({ Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND); tarea.run() }, "biblioteca")
                }.asCoroutineDispatcher()
                ArbitroViewModel(
                    { Arbitro { nombre -> Arbitro::class.java.getResource("/arbitro/$nombre")!!.readText() } },
                    Biblioteca(carpeta, Internet, System::currentTimeMillis),
                    DictadoAndroid(app),
                    LecturaAndroid(app),
                    ClaudeAndroid(app),
                    carpeta,
                    { app.getSystemService(ConnectivityManager::class.java).run { activeNetwork != null && !isActiveNetworkMetered } },
                    fondo,
                    Dispatchers.Default.limitedParallelism(1),
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(FLAG_KEEP_SCREEN_ON)
        setContent { Inicio(vm, arbitro) }
    }

    // Las barras vuelven tras el teclado o al cambiar de app: se ocultan cada vez que se recupera el foco.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) WindowCompat.getInsetsController(window, window.decorView).run {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/**
 * La portada y, después, la app. Sale cada vez que se abre, salvo si fue Android quien la cerró por falta de memoria: al
 * volver a media partida tiene que estar la mesa.
 *
 * La app no se monta hasta que la portada se ha ido: cuesta un rato en el que no se dibuja nada, y hacerlo al tocar la
 * dejaba congelada. Así esa espera cae entre las dos, con la pantalla a oscuras.
 */
@Composable
fun Inicio(vm: MesaViewModel, arbitro: ArbitroViewModel) {
    var portada by rememberSaveable { mutableStateOf(true) }
    var destino by remember { mutableStateOf<Pantalla?>(null) }
    val salida = remember { Animatable(0f) }
    val telon = remember { Animatable(0f) }
    LaunchedEffect(destino) {
        val pantalla = destino ?: return@LaunchedEffect
        salida.animateTo(1f, tween(SALIDA_MS, easing = CAMARA))
        telon.snapTo(1f)
        vm.ir(pantalla)
        portada = false
        // En el primer fotograma se monta la app. Si el telón empezara a contar ahí, se abriría de golpe.
        repeat(2) { withFrameNanos {} }
        telon.animateTo(0f, tween(TELON_MS, easing = LinearEasing))
    }
    if (portada) {
        val partida = vm.ui.collectAsStateWithLifecycle().value.partida
        val aMedias = remember(partida) { partida != null && !partida.estado().terminada }
        // Solo cuenta el primer toque.
        fun ir(pantalla: Pantalla) {
            if (destino == null) destino = pantalla
        }
        Portada(salida.asState(), { ir(Pantalla.NUEVA) }, if (aMedias) ({ ir(Pantalla.MESA) }) else null)
    } else {
        App(vm, arbitro)
        val cubre by remember { derivedStateOf { telon.value > 0f } }
        if (cubre) Canvas(Modifier.fillMaxSize()) { drawRect(Color(PLOMO), alpha = telon.value) }
    }
}

/** La última partida que se ha enseñado en la mesa. */
private class Vista(var config: Config?)

@Composable
fun App(vm: MesaViewModel, arbitro: ArbitroViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val uiArbitro by arbitro.ui.collectAsStateWithLifecycle()
    BackHandler(ui.partida != null && ui.pantalla != Pantalla.MESA) {
        if (ui.confirmar) vm.cancelarEmpezar() else vm.ir(Pantalla.MESA)
    }
    BackHandler(uiArbitro.abierto) { if (!arbitro.volver()) arbitro.cerrar() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { arbitro.parar() }
    val pedirMicrofono = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), arbitro::permiso)
    LaunchedEffect(uiArbitro.pidePermiso) { if (uiArbitro.pidePermiso) pedirMicrofono.launch(Manifest.permission.RECORD_AUDIO) }
    val vista = remember { Vista(ui.partida?.config) }
    val galeria = remember(vm) { Galeria(vm.ilustraciones) }
    val dos = ui.partida?.config?.jugadores?.size == 2
    val vertical = dos && ui.vertical && ui.pantalla == Pantalla.MESA
    // El teclado sale siempre en horizontal, así que para escribir la hoja también se pone así, sin la mesa detrás.
    if (vertical && uiArbitro.escribe) {
        Lienzo { PlacaArbitro(uiArbitro, arbitro, FONDO_LISO, vertical = false, jugadores = 2) }
        return
    }
    Lienzo(vertical) {
        val partida = ui.partida
        when {
            partida == null || ui.pantalla == Pantalla.NUEVA -> Nueva(ui, vm, galeria)
            ui.pantalla == Pantalla.HISTORIAL -> Registro(partida, vm)
            else -> {
                // Solo se enciende una partida recién puesta, no la que ya había al abrir la app ni al volver a la mesa.
                Mesa(partida, ui, vm, galeria, enciende = remember(partida.config) { vista.config !== partida.config }, uiArbitro, arbitro)
                SideEffect { vista.config = partida.config }
            }
        }
    }
}

/**
 * Lienzo de 1280 × 800 centrado: dentro, 1 dp es una unidad de la maqueta. Con [vertical] es de 800 × 1280 y, como
 * la pantalla está bloqueada en horizontal, se dibuja tumbado, con lo de abajo hacia la izquierda.
 */
@Composable
fun Lienzo(vertical: Boolean = false, fondo: Color = Color(PLOMO), contenido: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(fondo), contentAlignment = Alignment.Center) {
        val apaisada = constraints.maxWidth >= constraints.maxHeight
        val ancho = if (vertical) ALTO else ANCHO
        val alto = if (vertical) ANCHO else ALTO
        val tumbado = vertical && apaisada
        val escala = if (tumbado) minOf(constraints.maxWidth / alto.toFloat(), constraints.maxHeight / ancho.toFloat())
        else minOf(constraints.maxWidth / ancho.toFloat(), constraints.maxHeight / alto.toFloat())
        CompositionLocalProvider(LocalDensity provides Density(escala, fontScale = 1f)) {
            Box(
                if (tumbado) Modifier.requiredSize(alto.dp, ancho.dp).testTag("lienzo")
                else Modifier.requiredSize(ancho.dp, alto.dp).testTag("lienzo"),
                Alignment.Center,
            ) {
                Box(Modifier.requiredSize(ancho.dp, alto.dp).rotate(if (tumbado) 90f else 0f), content = contenido)
            }
        }
    }
}
