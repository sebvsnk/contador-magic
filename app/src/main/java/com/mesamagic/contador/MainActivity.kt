package com.mesamagic.contador

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mesamagic.contador.cartas.Ilustraciones
import com.mesamagic.contador.cartas.Internet
import com.mesamagic.contador.cartas.Scryfall
import com.mesamagic.contador.guardado.Almacen
import com.mesamagic.contador.juego.Config
import com.mesamagic.contador.mesa.Galeria
import com.mesamagic.contador.mesa.Mesa
import com.mesamagic.contador.mesa.Nueva
import com.mesamagic.contador.mesa.Registro
import kotlinx.coroutines.Dispatchers
import java.io.File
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(FLAG_KEEP_SCREEN_ON)
        setContent { App(vm) }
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

/** La última partida que se ha enseñado en la mesa. */
private class Vista(var config: Config?)

@Composable
fun App(vm: MesaViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    BackHandler(ui.partida != null && ui.pantalla != Pantalla.MESA) {
        if (ui.confirmar) vm.cancelarEmpezar() else vm.ir(Pantalla.MESA)
    }
    val vista = remember { Vista(ui.partida?.config) }
    val galeria = remember(vm) { Galeria(vm.ilustraciones) }
    Lienzo {
        val partida = ui.partida
        when {
            partida == null || ui.pantalla == Pantalla.NUEVA -> Nueva(ui, vm, galeria)
            ui.pantalla == Pantalla.HISTORIAL -> Registro(partida, vm)
            else -> {
                // Solo se enciende una partida recién puesta, no la que ya había al abrir la app ni al volver a la mesa.
                Mesa(partida, ui, vm, galeria, enciende = remember(partida.config) { vista.config !== partida.config })
                SideEffect { vista.config = partida.config }
            }
        }
    }
}

/** Lienzo de 1280 × 800 centrado: dentro, 1 dp es una unidad de la maqueta. */
@Composable
fun Lienzo(contenido: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF0E1013)), contentAlignment = Alignment.Center) {
        val escala = minOf(constraints.maxWidth / ANCHO.toFloat(), constraints.maxHeight / ALTO.toFloat())
        CompositionLocalProvider(LocalDensity provides Density(escala, fontScale = 1f)) {
            Box(Modifier.requiredSize(ANCHO.dp, ALTO.dp).testTag("lienzo"), content = contenido)
        }
    }
}
