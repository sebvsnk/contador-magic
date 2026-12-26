package com.mesamagic.contador.mesa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.Borrador
import com.mesamagic.contador.MAX_JUGADORES
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.PASO_VIDAS
import com.mesamagic.contador.Pantalla
import com.mesamagic.contador.Ui
import com.mesamagic.contador.dibujo.COLORES
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.DORADO
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Sitio
import com.mesamagic.contador.dibujo.dibujo
import com.mesamagic.contador.dibujo.disposicion
import com.mesamagic.contador.dibujo.sitios
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Formato
import com.mesamagic.contador.juego.Jugador
import com.mesamagic.contador.juego.tieneComandante
import com.mesamagic.contador.juego.vidasIniciales
import kotlin.math.roundToInt

const val FONDO_OPCION = 0xFF1F2329
private const val TINTA_DORADO = 0xFF1C1710

/** La mesa en pequeño: 688 de ancho en vez de 1280. */
private const val MINI = 0.5375f
private const val ANCHO_CAMPO = 152
private const val MAX_NOMBRE = 16
private const val MAX_COMANDANTE = 32

/** Tapa la columna izquierda sin llegar a la mesa pequeña. */
private const val ANCHO_CANDIDATOS = 516

@Composable
fun Nueva(ui: Ui, vm: MesaViewModel, galeria: Galeria) {
    val b = ui.borrador
    var marco by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var contenido by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var pieEnfocado by remember { mutableStateOf<Float?>(null) }
    // Lo último que ha elegido cada uno en la lista, que hay que copiar en su campo.
    val puestos = remember { mutableStateMapOf<Int, Puesto>() }
    val teclado = WindowInsets.ime
    val foco = LocalFocusManager.current

    /** Hasta dónde se ve, contando desde arriba del lienzo: el teclado tapa el resto. */
    fun Density.aLaVista(m: LayoutCoordinates): Float =
        m.findRootCoordinates().size.height - teclado.getBottom(this) - m.positionInRoot().y

    Box(Modifier.fillMaxSize().onGloballyPositioned { marco = it }) {
        Row(
            Modifier
                .fillMaxSize()
                .offset {
                    // Con el teclado abierto, sube lo justo para que se vea el campo en el que se escribe.
                    val m = marco?.takeIf { it.isAttached }
                    val pie = pieEnfocado
                    val sube = if (m == null || pie == null || teclado.getBottom(this) == 0) 0f
                    else pie + 12.dp.toPx() - aLaVista(m)
                    IntOffset(0, -sube.coerceAtLeast(0f).roundToInt())
                }
                .onGloballyPositioned { contenido = it }
                .padding(horizontal = 48.dp, vertical = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(56.dp),
        ) {
            Column(Modifier.width(440.dp).fillMaxHeight(), Arrangement.spacedBy(20.dp)) {
                Linea("Nueva partida", cifra(56, 56))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (f in Formato.entries) {
                        val elegido = f == b.formato
                        Opcion(f, if (elegido) b.vidas else f.vidasIniciales(b.n), elegido) { vm.editar(b.copy(formato = f)) }
                    }
                }
                Leyenda()
                Spacer(Modifier.weight(1f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VidasIniciales(b.vidas) { vm.editar(b.copy(vidas = b.vidas + it)) }
                    if (b.formato.tieneComandante) ConIlustraciones(ui.ilustraciones, vm::ponerIlustraciones)
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(20.dp)) {
                Cuantos(b.n) { vm.editar(b.copy(n = it)) }
                BasicText(
                    "Cada uno escribe su nombre en su sitio.\n" +
                        "Toca un panel para marcar quién empieza. Si no, se sortea.",
                    style = letra(18, linea = 23),
                )
                Box(Modifier.size(688.dp, 430.dp)) {
                    // En dos filas, cada uno está en el mismo lugar mire hacia donde mire. En una, no.
                    val enUnaFila = ui.haciaAbajo && ui.enUnaFila
                    val lugares = remember(b.n, enUnaFila) { sitios(b.n, disposicion(b.n, vertical = false, enUnaFila, enUnaFila)) }
                    for (s in lugares) Asiento(s, b.empieza == s.jugador) {
                        vm.editar(b.copy(empieza = s.jugador.takeIf { it != b.empieza }))
                    }
                    for (s in lugares) key(s.jugador) {
                        Campos(s, b, vm, puestos) { campo -> pieEnfocado = campo?.let { contenido?.localBoundingBoxOf(it)?.bottom } }
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (ui.partida != null) {
                        Boton("Volver", { vm.ir(Pantalla.MESA) }, alto = 72, margen = 24, tamano = 20)
                    }
                    if (ui.hayAnterior) {
                        Boton("Recuperar la anterior", vm::recuperarAnterior, alto = 72, margen = 20, tamano = 18)
                    }
                    Boton(
                        "Empezar con ${b.n} jugadores", vm::empezar, Modifier.weight(1f),
                        fondo = DORADO, tinta = TINTA_DORADO, alto = 72, tamano = 24,
                    )
                }
            }
        }
        ui.busqueda?.let { busqueda ->
            Candidatos(
                busqueda,
                ui.mazos,
                ui.recientes,
                ui.ilustraciones,
                b.jugadores[busqueda.jugador].nombre.trim().ifEmpty { "Jugador ${busqueda.jugador + 1}" },
                galeria,
                {
                    vm.elegir(busqueda.jugador, it)
                    puestos[busqueda.jugador] = Puesto(it.comandante)
                    foco.clearFocus()
                },
                vm::guardarMazo,
                // Sin soltar el campo, volver a tocarlo no enseñaría otra vez la lista.
                { vm.dejarDeBuscar(); foco.clearFocus() },
                // No sube con el resto: ocupa lo que deja libre el teclado.
                Modifier.layout { medible, limites ->
                    val m = marco?.takeIf { it.isAttached }
                    val alto = (if (m == null) limites.maxHeight else aLaVista(m).roundToInt()).coerceIn(0, limites.maxHeight)
                    val hecho = medible.measure(Constraints.fixed(ANCHO_CANDIDATOS.dp.roundToPx(), alto))
                    layout(hecho.width, hecho.height) { hecho.place(0, 0) }
                },
            )
        }
        if (ui.confirmar) Confirmar(ui.hayAnterior, vm)
    }
}

/** Un nombre elegido en la lista. Elegir dos veces el mismo son dos distintos. */
private class Puesto(val nombre: String)

@Composable
private fun Opcion(formato: Formato, vidas: Int, elegido: Boolean, alElegir: () -> Unit) {
    val tinta = if (elegido) PLOMO else CREMA
    val contadores = formato.contadores.joinToString { it.titulo.lowercase() }
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(Esquina)
            .background(Color(if (elegido) CREMA else FONDO_OPCION))
            .clickable(role = Role.RadioButton, onClick = alElegir)
            .semantics { selected = elegido; contentDescription = "${formato.titulo}: $contadores" }
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Linea(formato.titulo, letra(22, FontWeight.ExtraBold, tinta), Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (contador in formato.contadores) Icono(dibujo(contador), 28.dp)
        }
        Linea("$vidas", cifra(38, 38, tinta).copy(textAlign = TextAlign.End), Modifier.width(56.dp))
    }
}

@Composable
private fun Leyenda() = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    for (fila in Formato.COMMANDER.contadores.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        fila.forEachIndexed { i, contador -> Explicacion(contador, Modifier.weight(if (i == 0) 1.3f else 1f)) }
    }
}

@Composable
private fun Explicacion(contador: Contador, modifier: Modifier) =
    Row(modifier, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Icono(dibujo(contador), 28.dp)
        Linea(contador.titulo, letra(18, linea = 23))
    }

@Composable
private fun VidasIniciales(vidas: Int, alCambiar: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Linea("Vidas iniciales", letra(20, FontWeight.Bold), Modifier.weight(1f))
        BotonSigno("−", "Bajar 5 vidas", { alCambiar(-PASO_VIDAS) })
        Linea("$vidas", cifra(52, 56), Modifier.width(84.dp).testTag("vidasIniciales"))
        BotonSigno("+", "Subir 5 vidas", { alCambiar(PASO_VIDAS) })
    }

@Composable
private fun Cuantos(n: Int, alElegir: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth().height(56.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Linea("Jugadores", letra(20, FontWeight.Bold), Modifier.weight(1f))
        for (k in 2..MAX_JUGADORES) Casilla("$k jugadores", k == n, { alElegir(k) }) { tinta -> Linea("$k", cifra(34, 34, tinta)) }
    }

@Composable
private fun ConIlustraciones(si: Boolean, alCambiar: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().height(48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Linea("Ilustraciones", letra(20, FontWeight.Bold), Modifier.weight(1f))
        for (opcion in listOf(true, false)) {
            Casilla(if (opcion) "Con ilustraciones" else "Sin ilustraciones", opcion == si, { alCambiar(opcion) }) { tinta ->
                Linea(if (opcion) "Sí" else "No", letra(20, FontWeight.ExtraBold, tinta))
            }
        }
    }

/** Una opción de una fila en la que solo se puede elegir una. */
@Composable
private fun Casilla(descripcion: String, elegida: Boolean, alElegir: () -> Unit, dentro: @Composable (tinta: Long) -> Unit) = Box(
    Modifier
        .size(64.dp, 56.dp)
        .clip(Esquina)
        .background(Color(if (elegida) CREMA else FONDO_OPCION))
        .clickable(role = Role.RadioButton, onClick = alElegir)
        .semantics { selected = elegida; contentDescription = descripcion },
    contentAlignment = Alignment.Center,
) { dentro(if (elegida) PLOMO else CREMA) }

/** El cristal de cada sitio en pequeño. Tocarlo marca quién empieza. */
@Composable
private fun Asiento(s: Sitio, empieza: Boolean, alTocar: () -> Unit) = Box(
    Modifier
        .offset((s.x * MINI).dp, (s.y * MINI).dp)
        .size((s.ancho * MINI).dp, (s.medidas.alto * MINI).dp)
        .rotate(if (s.abajo) 0f else 180f)
        .clip(remember(s) { contorno(s) })
        .background(Color(COLORES[s.jugador].first))
        .clickable(role = Role.Checkbox, onClick = alTocar)
        .semantics { selected = empieza; contentDescription = "Empieza Jugador ${s.jugador + 1}" },
)

/** Los campos no se giran aunque el sitio sea de los de arriba: se rellenan todos desde el mismo lado. */
@Composable
private fun Campos(s: Sitio, b: Borrador, vm: MesaViewModel, puestos: MutableMap<Int, Puesto>, alEnfocar: (LayoutCoordinates?) -> Unit) {
    val i = s.jugador
    val media = (s.arribaIzq + s.arribaDer + s.abajoDer + s.abajoIzq) / 4
    val centro = s.x + if (s.abajo) media else s.ancho - media
    val quien = "Jugador ${i + 1}"
    // Con cinco o seis en una fila, los campos no caben a su ancho.
    val ancho = minOf(ANCHO_CAMPO, (s.ancho * MINI).toInt() - 10)
    val justo = ancho < ANCHO_CAMPO
    fun cambiar(como: (Jugador) -> Jugador) {
        val actual = vm.ui.value.borrador
        vm.editar(actual.copy(jugadores = actual.jugadores.mapIndexed { k, j -> if (k == i) como(j) else j }))
    }
    Column(Modifier.offset((centro * MINI - ancho / 2f).dp, (s.y * MINI).dp + 35.dp).width(ancho.dp)) {
        Row(Modifier.fillMaxWidth().height(26.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Linea(quien, letra(17, FontWeight.ExtraBold, COLORES[i].second, 22))
            if (b.empieza == i && !justo) Empieza()
        }
        Campo("Nombre de $quien", "Nombre", b.jugadores[i].nombre, MAX_NOMBRE, justo, { vm.dejarDeBuscar(); alEnfocar(it) }) { texto ->
            cambiar { it.copy(nombre = texto) }
        }
        if (b.formato.tieneComandante) {
            Spacer(Modifier.height(8.dp))
            Campo(
                "Comandante de $quien", "Comandante", b.jugadores[i].comandante, MAX_COMANDANTE, justo,
                { vm.buscarComandante(i); alEnfocar(it) },
                elegido = puestos[i],
                accion = ImeAction.Done,
                alBorrar = { vm.borrarComandante(i) },
            ) {
                // En cuanto escribe otra cosa, manda lo escrito.
                if (it != puestos[i]?.nombre) puestos.remove(i)
                vm.escribirComandante(i, it)
            }
        }
        if (b.empieza == i && justo) {
            Spacer(Modifier.height(10.dp))
            Empieza()
        }
    }
}

@Composable
private fun Empieza() = Linea(
    "Empieza",
    letra(15, FontWeight.ExtraBold, CREMA, 18),
    Modifier.clip(Esquina).background(Color(PLOMO)).padding(horizontal = 6.dp, vertical = 2.dp),
)

@Composable
private fun Campo(
    descripcion: String,
    pista: String,
    inicial: String,
    maximo: Int,
    justo: Boolean,
    alEnfocar: (LayoutCoordinates?) -> Unit,
    elegido: Puesto? = null,
    accion: ImeAction = ImeAction.Next,
    alBorrar: (() -> Unit)? = null,
    alCambiar: (String) -> Unit,
) {
    val campo = rememberTextFieldState(inicial)
    // Solo al elegir en la lista. Copiar siempre lo que hay fuera borraría letras al escribir deprisa.
    LaunchedEffect(elegido) { if (elegido != null) campo.setTextAndPlaceCursorAtEnd(elegido.nombre) }
    var sitio by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val (cuerpo, margen) = if (justo) 15 to 8.dp else 19 to 12.dp
    LaunchedEffect(campo) { snapshotFlow { campo.text.toString() }.collect { alCambiar(it) } }
    BasicTextField(
        campo,
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .onGloballyPositioned { sitio = it }
            .onFocusChanged { if (it.isFocused) alEnfocar(sitio) }
            .semantics { contentDescription = descripcion },
        inputTransformation = InputTransformation { if (length > maximo) replace(maximo, length, "") },
        textStyle = letra(cuerpo, FontWeight.Bold, PLOMO),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, imeAction = accion),
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(Color(PLOMO)),
        decorator = { dentro ->
            Row(
                Modifier.fillMaxSize().clip(Esquina).background(Color(CREMA)).border(2.dp, Color(PLOMO), Esquina),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val borrable = alBorrar != null && campo.text.isNotEmpty()
                Box(Modifier.weight(1f).padding(start = margen, end = if (borrable) 0.dp else margen), Alignment.CenterStart) {
                    if (campo.text.isEmpty()) Linea(pista, letra(cuerpo, color = 0xFF6B6A66))
                    dentro()
                }
                if (alBorrar != null && borrable) Equis(if (justo) 32 else 38, "Borrar el ${descripcion.replaceFirstChar(Char::lowercase)}") {
                    alBorrar()
                    campo.clearText()
                }
            }
        },
    )
}

@Composable
private fun Equis(ancho: Int, descripcion: String, alPulsar: () -> Unit) = Canvas(
    Modifier
        .size(ancho.dp, 48.dp)
        .clickable(role = Role.Button, onClick = alPulsar)
        .semantics { contentDescription = descripcion },
) {
    val brazo = 5.5.dp.toPx()
    for (lado in listOf(-1, 1)) {
        val punta = Offset(brazo, brazo * lado)
        drawLine(Color(PLOMO), center - punta, center + punta, 2.6.dp.toPx(), StrokeCap.Round)
    }
}

/** Tapa la pantalla sin abrir otra ventana, que volvería a sacar las barras del sistema. */
@Composable
private fun Confirmar(hayAnterior: Boolean, vm: MesaViewModel) = Box(
    Modifier
        .fillMaxSize()
        .background(Color(PLOMO).copy(alpha = 0.85f))
        .clickable(remember { MutableInteractionSource() }, indication = null, onClick = vm::cancelarEmpezar),
    contentAlignment = Alignment.Center,
) {
    Column(
        Modifier
            .width(560.dp)
            .clip(Esquina)
            .background(Color(FONDO_OPCION))
            .clickable(remember { MutableInteractionSource() }, indication = null) {}
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Linea("Hay una partida en curso", cifra(40, 44))
        BasicText(
            "Si empiezas otra, la de ahora se guarda y podrás recuperarla desde esta pantalla." +
                if (hayAnterior) " Sustituye a la que ya había guardada." else "",
            style = letra(20, linea = 26),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Boton("Seguir con ella", { vm.ir(Pantalla.MESA) }, Modifier.weight(1f), fondo = CREMA, alto = 64, tamano = 20)
            Boton("Empezar otra", vm::confirmarEmpezar, Modifier.weight(1f), alto = 64, tamano = 20)
        }
    }
}
