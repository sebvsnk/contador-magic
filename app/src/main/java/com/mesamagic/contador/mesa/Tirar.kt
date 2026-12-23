package com.mesamagic.contador.mesa

import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mesamagic.contador.dibujo.COLORES
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.Dibujo
import com.mesamagic.contador.dibujo.Disposicion
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Sitio
import com.mesamagic.contador.dibujo.dibujo
import com.mesamagic.contador.dibujo.isla
import com.mesamagic.contador.dibujo.petalos
import com.mesamagic.contador.juego.Azar
import com.mesamagic.contador.juego.Config
import com.mesamagic.contador.juego.Estado
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.Tirada
import com.mesamagic.contador.juego.nombre

private const val SORTEO_MS = 630
private const val VUELTAS = 9
private const val RUEDA_MS = 1300
private const val SALTO_MS = 1000

/** Lo que tardan en salir las placas del resultado, ya con el dado parado. */
private const val PLACAS_MS = 220
private const val FONDO_RESULTADO = 0xFF1B1E24
private val DADOS = Azar.entries - Azar.MONEDA - Azar.RIVAL

private val Azar.dura get() = when (this) {
    Azar.RIVAL -> SORTEO_MS
    Azar.MONEDA -> SALTO_MS
    else -> RUEDA_MS
}

/** La última tirada en el centro de la mesa. En el sorteo, mientras gira, [valor] va cambiando y no es el que saldrá. */
class Salida(val tirada: Tirada, val valor: Int, val girando: Boolean, private val reloj: State<Float>) {
    val que get() = tirada.que

    /** El rival que se está sorteando o que ya ha salido. */
    val rival: Int? get() = valor.takeIf { que == Azar.RIVAL }

    private val ms get() = reloj.value * (que.dura + PLACAS_MS)

    /** Cuánto lleva rodando, de 0 a 1. Cambia en cada fotograma: solo se lee al dibujar. */
    fun vuelo(): Float = (ms / que.dura).coerceAtMost(1f)

    /** Cuánto han salido las placas, de 0 a 1. */
    fun placas(): Float = ((ms - que.dura) / PLACAS_MS).coerceIn(0f, 1f)
}

/** La última tirada desde que esto está en pantalla. Ya está apuntada cuando empieza a girar. */
@Composable
fun salida(partida: Partida, estado: Estado): Salida? {
    val ultima = partida.cambios.lastOrNull { it is Tirada } as Tirada?
    val deAntes = remember { ultima?.id }
    val dura = ultima?.que?.dura ?: 0
    val reloj = avance(paso(ultima?.id), dura + PLACAS_MS, LinearEasing)
    val vuelta by remember(reloj) {
        derivedStateOf {
            val lleva = reloj.value * (dura + PLACAS_MS) / dura
            if (lleva >= 1f) VUELTAS else if (ultima?.que == Azar.RIVAL) (lleva * VUELTAS).toInt() else 0
        }
    }
    if (ultima == null || ultima.id == deAntes) return null
    val girando = vuelta < VUELTAS
    val valor = remember(ultima.id, vuelta) {
        // Puede quedarse sin rivales a mitad del giro, si alguien cae.
        if (girando) estado.posibles(ultima.que).randomOrNull() ?: ultima.resultado else ultima.resultado
    }
    return Salida(ultima, valor, girando, reloj)
}

/** La isla y el centro de la mesa mientras se tira. */
@Composable
fun Tirar(
    config: Config,
    estado: Estado,
    salida: Salida?,
    disposicion: Disposicion,
    sitios: List<Sitio>,
    cristal: Cristal,
    zona: Caja,
    alTirar: (Azar) -> Unit,
    cerrar: () -> Unit,
) {
    // Hasta que se para no se puede repetir: un doble toque no debe apuntar dos tiradas.
    val tirar: (Azar) -> Unit = { if (salida?.girando != true) alTirar(it) }
    val hueco = Arrangement.spacedBy(5.dp)
    Flotante(cristal, zona, isla(disposicion, dados = true)) {
        Row(Modifier.weight(1f), hueco) {
            val boton = Modifier.fillMaxHeight()
            BotonClaro("Cerrar", cerrar, boton.width(84.dp), RADIO_BOTON)
            Lanzar(Azar.MONEDA, "Moneda", salida, tirar, boton.weight(1f))
            if (estado.posibles(Azar.RIVAL).size > 1) Lanzar(Azar.RIVAL, "Rival al azar", salida, tirar, boton.weight(1.35f))
        }
        Box(Modifier.width(VACIO_CENTRAL.dp))
        val columnas = if (disposicion == Disposicion.VERTICAL) 3 else DADOS.size
        Column(Modifier.weight(1f), hueco) {
            for (fila in DADOS.chunked(columnas)) Row(Modifier.weight(1f), hueco) {
                for (dado in fila) Lanzar(
                    dado, dado.name, salida, tirar,
                    Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "Lanzar un dado de ${dado.caras}" },
                    icono = if (columnas == 3) 26 else 22,
                )
            }
        }
    }
    val (x, y) = when (disposicion) {
        Disposicion.FILAS -> 530 to 290
        Disposicion.VERTICAL -> 290 to 530
        Disposicion.LADO, Disposicion.ABAJO -> 530 to 0
    }
    Resultado(config, estado, salida, Modifier.offset(x.dp, y.dp), disposicion) { if (salida != null) tirar(salida.que) }
    if (salida == null || salida.que == Azar.RIVAL) return
    val centro = x + LADO_RESULTADO / 2f to y + LADO_RESULTADO / 2f
    Rodando(salida, sitios, estado.turno, todaLaMesa(disposicion), centro)
    if (salida.girando) return
    Letrero(texto(config, salida), salida, centro.first, centro.second + LEJOS_PLACA)
    if (!disposicion.unSentido) Letrero(texto(config, salida), salida, centro.first, centro.second - LEJOS_PLACA, Modifier.rotate(180f))
}

private const val LADO_RESULTADO = 220

/** Del centro del dado al de las placas: sin salirse casi del círculo, para no tapar las vidas. */
private const val LEJOS_PLACA = 91f
private const val ALTO_PLACA = 48

private fun texto(config: Config, salida: Salida) = when (salida.que) {
    Azar.MONEDA -> if (salida.valor == 1) "Cara" else "Sello"
    Azar.RIVAL -> config.nombre(salida.valor)
    else -> "${salida.valor}"
}

/** Lo que ha salido, escrito junto al dado para quien está de ese lado. */
@Composable
private fun Letrero(texto: String, salida: Salida, x: Float, y: Float, modifier: Modifier = Modifier) {
    val moneda = salida.que == Azar.MONEDA
    val ancho = if (moneda) 116 else 98
    val forma = RoundedCornerShape(50)
    Box(
        Modifier.offset((x - ancho / 2).dp, (y - ALTO_PLACA / 2).dp).size(ancho.dp, ALTO_PLACA.dp).testTag("letrero")
            .graphicsLayer {
                val k = LLEGA.transform(salida.placas())
                scaleX = k
                scaleY = k
                alpha = k
            }
            .then(modifier)
            .background(Color(PLOMO).copy(alpha = 0.92f), forma)
            .border(1.5.dp, Color.White.copy(alpha = 0.28f), forma),
        Alignment.Center,
    ) {
        // Las cifras de esta letra quedan bajas en su línea.
        if (moneda) Linea(texto, cifra(38, 42)) else Linea(texto, cifra(56, 48), Modifier.offset(y = (-4).dp))
        // Lleva la misma raya que en el dado, porque desde el otro lado un 6 parece un 9.
        if (salida.que.caras > 8 && (salida.valor == 6 || salida.valor == 9)) {
            Box(Modifier.align(Alignment.BottomCenter).offset(y = (-3).dp).size(24.dp, 3.dp).background(Color(CREMA)))
        }
    }
}

/** Lo que ocupa el resultado en medio de la isla. */
private const val VACIO_CENTRAL = 236

@Composable
private fun Lanzar(que: Azar, texto: String, salida: Salida?, tirar: (Azar) -> Unit, modifier: Modifier, icono: Int = 30) = Row(
    modifier
        .casilla(if (salida?.que == que) VAHO_ENCENDIDO else VAHO, RADIO_BOTON)
        .clickable(role = Role.Button) { tirar(que) },
    Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    Alignment.CenterVertically,
) {
    Icono(dibujo(que), icono.dp)
    Linea(texto, letra(if (icono < 26) 16 else 18, FontWeight.ExtraBold))
}

/** El centro de la mesa, donde está el micrófono y con el mismo rosetón: ahí se para lo que se lanza y sale el rival. */
@Composable
private fun Resultado(
    config: Config,
    estado: Estado,
    salida: Salida?,
    modifier: Modifier,
    disposicion: Disposicion,
    alPulsar: () -> Unit,
) {
    val rival = salida?.rival
    val encendido = rival ?: estado.turno
    val petalos = remember(estado.jugadores.size, encendido) { petalos(estado.jugadores.size, encendido, dentro = 66) }
    val (fondo, tinta) = rival?.let { COLORES[it] } ?: (FONDO_RESULTADO to CREMA)
    Box(
        modifier
            .size(LADO_RESULTADO.dp)
            .clip(CircleShape)
            .background(Color(PLOMO))
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = when {
                    salida == null -> "Elige qué lanzar"
                    salida.girando -> "Girando"
                    else -> "${texto(config, salida)}. Lanzar otra vez"
                }
            },
        Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / 160f, Offset.Zero) {
                rotate(if (disposicion == Disposicion.LADO) 90f else 0f, Offset(80f, 80f)) {
                    for (p in petalos) {
                        drawPath(p.camino, Color(p.color))
                        drawPath(p.camino, Color(PLOMO), style = Stroke(4f, join = StrokeJoin.Miter))
                    }
                }
            }
        }
        Column(
            Modifier.size(176.dp).clip(CircleShape).background(Color(fondo)),
            Arrangement.Center,
            Alignment.CenterHorizontally,
        ) {
            if (salida == null) Icono(Dibujo.D20, 96.dp)
            else if (rival != null && disposicion.unSentido) Rival(config.nombre(rival), tinta)
            else if (rival != null) {
                Media(config.nombre(rival), tinta, Modifier.rotate(180f))
                Box(Modifier.size(176.dp, 4.dp).background(Color(PLOMO)))
                Media(config.nombre(rival), tinta)
            }
        }
    }
}

/** Media esfera, con el rival para quien está de ese lado. */
@Composable
private fun Media(nombre: String, tinta: Long, modifier: Modifier = Modifier) = Box(
    // Hacia el centro, donde el círculo es más ancho.
    modifier.size(176.dp, 86.dp).padding(bottom = 18.dp),
    Alignment.Center,
) { Rival(nombre, tinta) }

@Composable
private fun Rival(nombre: String, tinta: Long) = BasicText(
    nombre,
    Modifier.widthIn(max = 134.dp),
    style = cifra(34, 40, tinta),
    overflow = TextOverflow.Ellipsis,
    softWrap = false,
    maxLines = 1,
    autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 34.sp, stepSize = 1.sp),
)
