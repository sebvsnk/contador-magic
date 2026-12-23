package com.mesamagic.contador.mesa

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mesamagic.contador.arbitro.ArbitroViewModel
import com.mesamagic.contador.arbitro.Datos
import com.mesamagic.contador.arbitro.Oido
import com.mesamagic.contador.arbitro.Paso
import com.mesamagic.contador.arbitro.UiArbitro
import com.mesamagic.contador.dibujo.ALTO_MESA
import com.mesamagic.contador.dibujo.ANCHO_MESA
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.DORADO
import com.mesamagic.contador.dibujo.Grenze
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.dibujo.petalos
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** La hoja del árbitro, en el centro de la mesa. */
fun cajaArbitro(vertical: Boolean) = if (vertical) Caja(28f, 75f, 744f, 1130f) else Caja(72f, 40f, 1136f, 720f)

/** Solo la mesa a oscuras, para cuando no se ve lo de detrás. */
val FONDO_LISO by lazy { copiar(ANCHO_MESA, ALTO_MESA) { drawRect(SUELO) } }

private const val RADIO_HOJA = 40f
private const val RADIO_GRANDE = 28f
private val VELO_MESA = Color(0x8008090C)
private val VIDRIO_ARBITRO = Tinte(Color(0xCC0F1115))
const val SUAVE_CLARO = 0xFFC9C4B8
private const val MB_DESCARGA = 54

/** [fondo] es lo que se ve a través del vidrio, con la esquina de la hoja en su origen. [jugadores]: los cristales del micrófono. */
@Composable
fun PlacaArbitro(ui: UiArbitro, vm: ArbitroViewModel, fondo: Fondo, vertical: Boolean, jugadores: Int) {
    val caja = cajaArbitro(vertical)
    val (ancho, alto) = if (vertical) ALTO_MESA to ANCHO_MESA else ANCHO_MESA to ALTO_MESA
    // Los toques no llegan a la mesa.
    Box(Modifier.size(ancho.dp, alto.dp).background(VELO_MESA).pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } })
    val cristal = remember(fondo) { Cristal(fondo, girado = false) { Color.Transparent } }
    // En su propia capa: así el vidrio se dibuja una vez, aunque lo de encima se mueva.
    Box(
        Modifier.offset((caja.x - MARGEN_CAPA).dp, (caja.y - MARGEN_CAPA).dp).size((caja.ancho + 2 * MARGEN_CAPA).dp, (caja.alto + 2 * MARGEN_CAPA).dp)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        Box(
            Modifier.offset(MARGEN_CAPA.dp, MARGEN_CAPA.dp).size(caja.ancho.dp, caja.alto.dp)
                .vidrio(cristal, Caja(0f, 0f, caja.ancho, caja.alto), RADIO_HOJA, VIDRIO_ARBITRO, LENTE_PLACA),
        )
    }
    Box(
        Modifier.offset(caja.x.dp, caja.y.dp).size(caja.ancho.dp, caja.alto.dp)
            .graphicsLayer { rotationZ = if (ui.girado && !ui.escribe) 180f else 0f }
            .clip(RoundedCornerShape(RADIO_HOJA.dp))
            .padding(16.dp),
    ) {
        when (ui.paso) {
            Paso.DATOS -> Descargar(ui.datos, vm)
            Paso.OIR, Paso.PENSAR -> Oir(ui, vm, jugadores)
            Paso.SIN_VOZ -> SinVoz(ui.oido, vm)
            Paso.ESCRIBIR -> Escribir(ui, vm)
            Paso.BUSCAR -> Buscar(ui, vm)
            Paso.RESPUESTA -> ui.respuesta?.let { Contestacion(ui, it, vm, vertical) }
        }
    }
}

private const val MARGEN_CAPA = 24f

// --- Escuchar ---

private val EJEMPLOS = listOf("¿Qué hace Anillo solar?", "¿Cuándo me muele la radiación?", "¿Puedo atacar con mareo de invocación?")

@Composable
private fun BoxScope.Oir(ui: UiArbitro, vm: ArbitroViewModel, jugadores: Int) {
    Estado(ui.datos, vm, Modifier.align(Alignment.TopEnd))
    if (ui.conInternet) {
        Column(Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 6.dp)) {
            BasicText("Dictado con internet", style = letra(18, color = SUAVE_CLARO, linea = 24))
            BotonDeVidrio("Cambiar", vm::dejarInternet, Modifier.padding(top = 4.dp).size(104.dp, 44.dp), 22f, 18, VAHO)
        }
    }
    Column(
        Modifier.fillMaxSize().padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 8.dp),
        Arrangement.spacedBy(22.dp),
        Alignment.CenterHorizontally,
    ) {
        Ondas(vm, ui.escuchando, ui.preparando, jugadores, vm::preguntar)
        val titulo = when {
            ui.paso == Paso.PENSAR -> "Un momento"
            ui.escuchando -> "Te escucho"
            ui.preparando -> "Preparando el micrófono…"
            else -> ui.aviso ?: "Toca el micrófono para hablar"
        }
        Titulo(titulo, TextAlign.Center)
        // Lo último que se ha dicho queda siempre a la vista.
        val rollo = rememberScrollState()
        LaunchedEffect(ui.texto) { rollo.scrollTo(Int.MAX_VALUE) }
        Column(Modifier.weight(1f).verticalScroll(rollo), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
            if (ui.texto.isNotEmpty()) {
                BasicText(
                    ui.texto,
                    Modifier.widthIn(max = 900.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    letra(36, linea = 44, alinear = TextAlign.Center),
                )
            }
            Entendido(ui.entendido, Arrangement.Center)
        }
        if (ui.texto.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText("También sirve preguntar así", style = letra(19, linea = 24))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (ejemplo in EJEMPLOS) Pastilla(ejemplo, HUMO, peso = FontWeight.Medium) { vm.responder(ejemplo) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotonDeVidrio("Cancelar", vm::cerrar, Modifier.size(200.dp, 56.dp), RADIO_GRANDE, 19, VAHO)
            BotonDeVidrio("Escribir", { vm.escribir() }, Modifier.size(200.dp, 56.dp), RADIO_GRANDE, 19, VAHO)
            if (ui.escuchando) BotonClaro("He terminado", vm::terminar, Modifier.size(280.dp, 56.dp), RADIO_GRANDE, 19)
            else if (!ui.preparando && ui.paso != Paso.PENSAR) BotonClaro("Hablar", vm::preguntar, Modifier.size(280.dp, 56.dp), RADIO_GRANDE, 19)
        }
    }
}

@Composable
fun Titulo(texto: String, alinear: TextAlign = TextAlign.Unspecified, color: Long = CREMA) =
    BasicText(texto, Modifier.semantics { heading() }, letra(44, FontWeight.Bold, color, 46, Grenze, alinear))

@Composable
private fun Entendido(que: List<String>, donde: Arrangement.Horizontal) {
    if (que.isEmpty()) return
    FlowRow(horizontalArrangement = donde, verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        BasicText("He entendido", Modifier.padding(end = 8.dp), letra(19, linea = 24))
        for (q in que) Box(Modifier.padding(horizontal = 4.dp)) { Pastilla(q, CHIP) }
    }
}

val CHIP = Color(0x21FFFFFF)

/** Una palabra o una frase corta en una cápsula. */
@Composable
fun Pastilla(
    texto: String,
    fondo: Color,
    modifier: Modifier = Modifier,
    peso: FontWeight = FontWeight.Bold,
    tinta: Long = CREMA,
    alPulsar: (() -> Unit)? = null,
) = Box(
    modifier
        .heightIn(min = if (alPulsar == null) 36.dp else 44.dp)
        .casilla(fondo, 22f, filo = 0.16f)
        .then(if (alPulsar == null) Modifier else Modifier.clickable(role = Role.Button, onClick = alPulsar))
        .padding(horizontal = 16.dp, vertical = 6.dp),
    Alignment.Center,
) { BasicText(texto, style = letra(19, peso, tinta, 24)) }

private const val ONDAS = 48
private val MICRO = camino("M0-20a7 7 0 0 1 7 7v12a7 7 0 0 1-14 0v-12a7 7 0 0 1 7-7ZM-14-2a14 14 0 0 0 28 0M0 12v8")

/** El micrófono con los cristales de los jugadores y unas ondas que siguen la voz. */
@Composable
private fun Ondas(vm: ArbitroViewModel, escuchando: Boolean, preparando: Boolean, jugadores: Int, alPulsar: () -> Unit) {
    val nivel by vm.nivel.collectAsStateWithLifecycle()
    val volumen = animateFloatAsState(if (escuchando) 0.15f + 0.85f * nivel else 0f, tween(120))
    val petalos = remember(jugadores) { petalos(jugadores, activo = null, dentro = 47) }
    Canvas(
        Modifier
            .size(196.dp)
            .clip(CircleShape)
            .then(
                if (escuchando || preparando) Modifier.semantics { contentDescription = if (escuchando) "Escuchando" else "Preparando" }
                else Modifier.clickable(role = Role.Button, onClick = alPulsar).semantics { contentDescription = "Hablar al árbitro" },
            )
            .graphicsLayer(),
    ) {
        scale(size.width / 196f, Offset.Zero) {
            translate(98f, 98f) {
                val fuerza = volumen.value
                repeat(ONDAS) { i ->
                    val a = i * 2 * PI / ONDAS
                    val largo = 4 + 16 * fuerza * abs(sin(i * 1.7) * cos(i * 0.61)).toFloat() + 4 * fuerza
                    val (x, y) = sin(a).toFloat() to -cos(a).toFloat()
                    drawLine(Color(CREMA), Offset(73 * x, 73 * y), Offset((73 + largo) * x, (73 + largo) * y), 4f, StrokeCap.Round, alpha = 0.72f)
                }
            }
            // Los cristales vienen en un cuadro de 160, con el centro en 80 y 75 de radio: aquí, 64.
            translate(98f - 80f, 98f - 80f) {
                scale(64f / 75f, Offset(80f, 80f)) {
                    for (p in petalos) {
                        drawPath(p.camino, Color(p.color))
                        drawPath(p.camino, Color(PLOMO), style = Stroke(3.5f, join = StrokeJoin.Miter))
                    }
                }
            }
            translate(98f, 98f) {
                drawCircle(Color(CREMA), 37f, Offset.Zero)
                drawPath(MICRO, Color(PLOMO), style = Stroke(4f, cap = StrokeCap.Round))
            }
        }
    }
}

// --- Datos ---

/** Con qué se contesta, arriba a la derecha, y cómo va la descarga. */
@Composable
private fun Estado(datos: Datos, vm: ArbitroViewModel, modifier: Modifier) = Column(
    modifier.padding(end = 10.dp, top = 6.dp).width(240.dp),
    Arrangement.spacedBy(4.dp),
    Alignment.End,
) {
    val texto = when {
        datos.avance != null -> avance(datos.avance)
        datos.fallo -> "No se ha podido descargar"
        datos.cargando -> PREPARANDO
        datos.edicion != null -> "Reglamento de\n${mes(datos.edicion)}"
        else -> "Sin las cartas ni el reglamento"
    }
    BasicText(texto, style = letra(18, color = SUAVE_CLARO, linea = 24, alinear = TextAlign.End))
    if (datos.avance == null && !datos.cargando) {
        BotonDeVidrio(if (datos.hay) "Actualizar" else "Descargar", { vm.bajar() }, Modifier.size(124.dp, 44.dp), 22f, 18, VAHO)
    }
}

private const val PREPARANDO = "Preparando las cartas…"

private fun avance(cuanto: Float) = if (cuanto < 0.92f) "Descargando: ${(cuanto / 0.92f * 100).toInt()} %" else PREPARANDO

private val MESES = mapOf(
    "January" to "enero", "February" to "febrero", "March" to "marzo", "April" to "abril", "May" to "mayo", "June" to "junio", "July" to "julio",
    "August" to "agosto", "September" to "septiembre", "October" to "octubre", "November" to "noviembre", "December" to "diciembre",
)

/** «November 6, 2026» → «noviembre de 2026». */
fun mes(edicion: String): String {
    val partes = edicion.replace(",", "").split(" ")
    return MESES[partes.first()]?.let { "$it de ${partes.last()}" } ?: edicion
}

@Composable
private fun BoxScope.Aviso(contenido: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.align(Alignment.Center).widthIn(max = 720.dp),
    Arrangement.spacedBy(22.dp),
    Alignment.CenterHorizontally,
    contenido,
)

@Composable
private fun BoxScope.Descargar(datos: Datos, vm: ArbitroViewModel) = Aviso {
    Titulo(if (datos.hay) "Todo listo" else "Preparar el árbitro", TextAlign.Center)
    val texto = when {
        datos.hay -> "Reglamento de ${mes(datos.edicion!!)} y ${datos.cartas} cartas. Ya no hace falta internet para preguntar."
        datos.fallo -> "No se ha podido descargar. Mira la conexión y vuelve a intentarlo. Mientras, ya puedes preguntar por las reglas más comunes."
        else -> "Hay que descargar una vez el reglamento oficial y el texto de todas las cartas: unos $MB_DESCARGA MB, mejor con wifi. Después funciona sin internet."
    }
    BasicText(texto, style = letra(24, linea = 32, alinear = TextAlign.Center))
    if (datos.avance != null) {
        BasicText(avance(datos.avance), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, letra(21, FontWeight.Bold, linea = 28))
        Box(Modifier.size(480.dp, 12.dp).clip(CircleShape).background(HUMO_DENSO)) {
            Box(Modifier.fillMaxSize().graphicsLayer { scaleX = datos.avance; transformOrigin = TransformOrigin(0f, 0.5f) }.background(Color(DORADO)))
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BotonDeVidrio("Volver a la mesa", vm::cerrar, Modifier.size(220.dp, 56.dp), RADIO_GRANDE, 19, VAHO)
        when {
            datos.hay -> BotonClaro("Preguntar", vm::preguntar, Modifier.size(280.dp, 56.dp), RADIO_GRANDE, 19)
            datos.avance != null -> BotonClaro("Preguntar mientras tanto", vm::masTarde, Modifier.size(280.dp, 56.dp), RADIO_GRANDE, 19)
            else -> {
                BotonDeVidrio("Ahora no", vm::masTarde, Modifier.size(200.dp, 56.dp), RADIO_GRANDE, 19, VAHO)
                BotonClaro("Descargar", { vm.bajar() }, Modifier.size(280.dp, 56.dp), RADIO_GRANDE, 19)
            }
        }
    }
}

@Composable
private fun BoxScope.SinVoz(oido: Oido?, vm: ArbitroViewModel) = Aviso {
    val (titulo, texto) = when (oido) {
        Oido.DESCARGABLE -> "Falta el dictado en español" to "Android lo puede descargar una vez, y luego oye sin internet."
        Oido.DESCARGANDO -> "Descargando el dictado" to "Android está bajando el español. Puede tardar unos minutos."
        Oido.NINGUNO -> "Esta tablet no tiene dictado" to "Puedes escribir la pregunta."
        else -> "No puedo oír sin internet" to "El dictado de esta tablet no tiene el español descargado."
    }
    Titulo(titulo, TextAlign.Center)
    BasicText(texto, style = letra(24, linea = 32, alinear = TextAlign.Center))
    if (oido != Oido.NINGUNO) {
        BasicText(
            "Si eliges dictar con internet, tu voz se manda al servicio de dictado de la tablet, que suele ser el de Google.",
            style = letra(20, color = SUAVE_CLARO, linea = 27, alinear = TextAlign.Center),
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val boton = Modifier.size(220.dp, 56.dp)
        BotonDeVidrio("Volver a la mesa", vm::cerrar, boton, RADIO_GRANDE, 19, VAHO)
        if (oido != Oido.NINGUNO) BotonDeVidrio("Dictar con internet", vm::dictarConInternet, boton, RADIO_GRANDE, 19, VAHO)
        if (oido == Oido.DESCARGABLE) BotonDeVidrio("Descargar el español", vm::bajarVoz, boton, RADIO_GRANDE, 19, VAHO)
        if (oido == Oido.DESCARGANDO) BotonDeVidrio("Probar otra vez", vm::preguntar, boton, RADIO_GRANDE, 19, VAHO)
        BotonClaro("Escribir", { vm.escribir() }, boton, RADIO_GRANDE, 19)
    }
}

// --- Escribir ---

/** Lo de abajo lo tapa el teclado: todo lo que hace falta va arriba. */
@Composable
private fun Escribir(ui: UiArbitro, vm: ArbitroViewModel) = Column(
    Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
    Arrangement.spacedBy(16.dp),
) {
    Titulo("Escribe la pregunta")
    ui.aviso?.let { BasicText(it, style = letra(20, linea = 26)) }
    CampoArbitro(ui.texto, "Por ejemplo: ¿puedo responder a un hechizo?", "Pregunta para el árbitro", ImeAction.Send, vm::cambiarTexto) { vm.responder(it) }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BotonDeVidrio("Cancelar", vm::cerrar, Modifier.size(200.dp, 56.dp), RADIO_GRANDE, 19, VAHO)
        if (ui.oido != Oido.NINGUNO) BotonDeVidrio("Hablar", vm::preguntar, Modifier.size(200.dp, 56.dp), RADIO_GRANDE, 19, VAHO)
        BotonClaro("Preguntar", { vm.responder(ui.texto) }, Modifier.size(280.dp, 56.dp), RADIO_GRANDE, 19)
    }
    Entendido(ui.entendido, Arrangement.Start)
}

@Composable
private fun Buscar(ui: UiArbitro, vm: ArbitroViewModel) = Column(
    Modifier.fillMaxSize().padding(start = 24.dp, top = 14.dp, end = 24.dp),
    Arrangement.spacedBy(14.dp),
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Titulo("Buscar en el reglamento") }
        BotonDeVidrio("Volver", { if (!vm.volver()) vm.cerrar() }, Modifier.size(160.dp, 48.dp), RADIO_BOTON, 19, VAHO)
    }
    if (ui.datos.edicion == null) {
        BasicText("Para buscar hay que descargar antes el reglamento.", style = letra(24, linea = 32))
        if (ui.datos.avance != null) BasicText(avance(ui.datos.avance), style = letra(21, linea = 28))
        else BotonClaro("Descargar", { vm.bajar() }, Modifier.size(280.dp, 56.dp), RADIO_GRANDE, 19)
        return@Column
    }
    CampoArbitro("", "Una palabra o un número: arrollar, 702.19", "Qué buscar", ImeAction.Search, vm::buscar) { vm.buscar(it) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ui.encontradas, key = { it.numero }) { cita ->
            val abierta = ui.regla?.takeIf { it.cita.numero == cita.numero }
            Column(
                Modifier.fillMaxWidth().casilla(HUMO, 20f, filo = 0.1f).clickable(role = Role.Button) { vm.verRegla(cita) }.padding(18.dp, 11.dp),
            ) {
                NumeroYTitulo(cita.numero, cita.titulo, CREMA)
                if (abierta != null) BasicText(abierta.texto.orEmpty(), Modifier.padding(top = 8.dp), letra(20, linea = 28))
            }
        }
        // Para poder subir la última por encima del teclado.
        item { Spacer(Modifier.height(320.dp)) }
    }
}

private const val MAX_LETRAS = 300

@Composable
private fun CampoArbitro(inicial: String, pista: String, descripcion: String, accion: ImeAction, alCambiar: (String) -> Unit, alAcabar: (String) -> Unit) {
    val campo = rememberTextFieldState(inicial)
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
    LaunchedEffect(campo) { snapshotFlow { campo.text.toString() }.collect { alCambiar(it) } }
    BasicTextField(
        campo,
        Modifier.fillMaxWidth().height(60.dp).focusRequester(foco).semantics { contentDescription = descripcion },
        inputTransformation = InputTransformation { if (length > MAX_LETRAS) replace(MAX_LETRAS, length, "") },
        textStyle = letra(24, FontWeight.Bold, PLOMO),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = accion),
        onKeyboardAction = { alAcabar(campo.text.toString()) },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(Color(PLOMO)),
        decorator = { dentro ->
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Color(CREMA)).padding(horizontal = 20.dp), Alignment.CenterStart) {
                if (campo.text.isEmpty()) Linea(pista, letra(24, color = 0xFF6B6A66))
                dentro()
            }
        },
    )
}
