package com.mesamagic.contador.mesa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.mesamagic.contador.arbitro.ArbitroViewModel
import com.mesamagic.contador.arbitro.Carta
import com.mesamagic.contador.arbitro.EDICION_REVISADA
import com.mesamagic.contador.arbitro.Nivel
import com.mesamagic.contador.arbitro.Reparto
import com.mesamagic.contador.arbitro.Respuesta
import com.mesamagic.contador.arbitro.SIMBOLO
import com.mesamagic.contador.arbitro.UiArbitro
import com.mesamagic.contador.arbitro.paraLeer
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Grenze
import com.mesamagic.contador.dibujo.MANAS
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.camino

/** Los colores de la hoja en la que se lee: clara si hay respuesta, oscura si no. */
private class Papel(val fondo: Color, val tinta: Long, val suave: Long, val ficha: Color)

private val CLARO = Papel(Color(0xF7F6F2E8), 0xFF14161A, 0xFF4C4A44, Color(0x120E1013))
private val OSCURO = Papel(Color(0x12FFFFFF), CREMA, SUAVE_CLARO, HUMO)
private const val ORO = 0xFFE5B43C
private const val AZUL = 0xFF1D5488
private const val ROJO = 0xFFB4392A
private const val AMBAR = 0xFFF0A028

@Composable
fun Contestacion(ui: UiArbitro, r: Respuesta, vm: ArbitroViewModel, vertical: Boolean) {
    val nada = r.nivel == Nivel.NADA
    val botones = listOfNotNull<@Composable (Modifier) -> Unit>(
        { BotonClaro(if (nada) "Decirlo de otra forma" else "Otra pregunta", vm::preguntar, it, 28f, 19) },
        {
            if (nada) BotonDeVidrio("Buscar en el reglamento", vm::irABuscar, it, 28f, 19, VAHO)
            else BotonDeVidrio(if (ui.leyendo) "Dejar de leer" else "Leer en voz alta", vm::leer, it, 28f, 19, VAHO)
        },
        if (nada) { { BotonDeVidrio("Preguntar a Claude", vm::preguntarAClaude, it, 28f, 19, VAHO) } } else null,
        { BotonDeVidrio("Girar al otro lado", vm::girar, it, 28f, 19, VAHO) },
        { BotonDeVidrio("Volver a la mesa", vm::cerrar, it, 28f, 19, VAHO) },
    )
    if (vertical) {
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp)) {
            Preguntado(ui, r, vm, Modifier.heightIn(max = 330.dp))
            Hoja(ui, r, vm, Modifier.weight(1f).fillMaxWidth())
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (par in botones.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (boton in par) boton(Modifier.weight(1f).height(56.dp))
                }
            }
        }
    } else {
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp)) {
            Column(Modifier.width(320.dp).fillMaxHeight(), Arrangement.spacedBy(8.dp)) {
                Preguntado(ui, r, vm, Modifier.weight(1f))
                for (boton in botones) boton(Modifier.fillMaxWidth().height(56.dp))
            }
            Hoja(ui, r, vm, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** Lo que se ha preguntado y lo que se ha entendido, que se puede corregir. */
@Composable
private fun Preguntado(ui: UiArbitro, r: Respuesta, vm: ArbitroViewModel, modifier: Modifier) = Column(
    modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 14.dp, top = 14.dp, end = 10.dp, bottom = 8.dp),
    Arrangement.spacedBy(14.dp),
) {
    BasicText("Árbitro", style = letra(40, FontWeight.Bold, linea = 40, familia = Grenze))
    Column {
        BasicText("Has preguntado", style = letra(18, color = SUAVE_CLARO, linea = 24))
        BasicText(r.pregunta, style = letra(24, linea = 30))
    }
    val separacion = Arrangement.spacedBy(8.dp)
    FlowRow(horizontalArrangement = separacion, verticalArrangement = separacion) {
        for (m in r.cartas) {
            Pastilla(m.carta.nombre, if (ui.corrigiendo == m.donde) VAHO_ENCENDIDO else CHIP, Modifier.semantics { contentDescription = "Carta: ${m.carta.nombre}. Corregir" }) {
                vm.corregir(m.donde)
            }
        }
        for (idea in r.ideas) Pastilla(idea, CHIP)
    }
    r.cartas.firstOrNull { it.donde == ui.corrigiendo }?.let { m ->
        BasicText("¿No es esa carta?", style = letra(18, color = SUAVE_CLARO, linea = 24))
        FlowRow(horizontalArrangement = separacion, verticalArrangement = separacion) {
            for (o in m.otras) Pastilla(o.nombre, HUMO) { vm.esLaCarta(m.donde, o.cual) }
            Pastilla("No es una carta", HUMO) { vm.esLaCarta(m.donde, null) }
        }
    }
    if (r.nivel != Nivel.REVISADA) for (d in r.dudas) {
        BasicText("¿«${d.palabra}» es una carta?", style = letra(18, color = SUAVE_CLARO, linea = 24))
        FlowRow(horizontalArrangement = separacion, verticalArrangement = separacion) {
            for (o in d.cartas) Pastilla(o.nombre, HUMO) { vm.esLaCarta(d.donde, o.cual) }
        }
    }
}

@Composable
private fun Hoja(ui: UiArbitro, r: Respuesta, vm: ArbitroViewModel, modifier: Modifier) {
    val nada = r.nivel == Nivel.NADA
    val papel = if (nada) OSCURO else CLARO
    val forma = RoundedCornerShape(26.dp)
    Column(
        modifier.clip(forma).background(papel.fondo).then(if (nada) Modifier.border(1.dp, Color(0x24FFFFFF), forma) else Modifier)
            .padding(start = 32.dp, top = 22.dp, end = 32.dp, bottom = 20.dp),
        Arrangement.spacedBy(15.dp),
    ) {
        Sello(ui, r, papel)
        ui.aviso?.let { aviso ->
            BasicText(aviso, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, letra(20, FontWeight.ExtraBold, papel.tinta, 26))
        }
        Column(Modifier.weight(1f).verticalScroll(remember(r) { ScrollState(0) }), Arrangement.spacedBy(15.dp)) { Cuerpo(r, papel, vm) }
        Reglas(ui, r, papel, vm)
    }
}

/** De dónde sale la respuesta y de cuándo es. */
@Composable
private fun Sello(ui: UiArbitro, r: Respuesta, papel: Papel) = FlowRow(
    Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    val (texto, fondo, tinta) = when {
        r.porRevisar -> Triple("Por revisar", Color(AMBAR), PLOMO)
        r.nivel == Nivel.REVISADA -> Triple("Respuesta revisada", Color(ORO), 0xFF14110C)
        r.nivel == Nivel.CARTAS -> Triple("Según las cartas", Color(AZUL), 0xFFFFFFFF)
        else -> Triple("Sin respuesta segura", Color(0x2EFFFFFF), CREMA)
    }
    Box(Modifier.clip(RoundedCornerShape(18.dp)).background(fondo).padding(16.dp, 6.dp)) {
        BasicText(texto, style = letra(19, FontWeight.ExtraBold, tinta, 24))
    }
    val porque = when {
        r.porRevisar -> "El reglamento ha cambiado en la ${r.citas.first { it.ahora == null }.numero}"
        r.nivel == Nivel.REVISADA -> "Reglamento de ${mes(ui.datos.edicion ?: EDICION_REVISADA)}"
        r.nivel == Nivel.CARTAS -> when (r.cartas.size) {
            1 -> "Texto oficial de la carta"
            2 -> "Texto oficial de las dos cartas"
            else -> "Texto oficial de las cartas"
        }
        else -> "No me lo invento"
    }
    BasicText(porque, style = letra(18, color = papel.suave, linea = 24))
}

@Composable
private fun ColumnScope.Cuerpo(r: Respuesta, papel: Papel, vm: ArbitroViewModel) {
    val normal = letra(20, color = papel.tinta, linea = 27)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Si se ha entendido otra cosa, se nota aquí.
        r.contesta?.let { BasicText("Contesto a: «$it»", style = letra(19, color = papel.suave, linea = 25)) }
        ConSimbolos(r.titular, letra(44, FontWeight.Bold, papel.tinta, 46, Grenze), Modifier)
    }
    r.ejemplo?.let { Ejemplo(it, papel) }
    // Solo hay sitio para dos a lo ancho.
    for (fila in r.cartas.map { it.carta }.distinctBy { it.cara.nombre }.chunked(2)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) {
            for (carta in fila) Ficha(carta, papel, Modifier.weight(1f).fillMaxHeight())
        }
    }
    if (r.pasos.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val paso = letra(21, color = papel.tinta, linea = 28)
        r.pasos.forEachIndexed { i, texto ->
            Row {
                BasicText("${i + 1}.", Modifier.width(32.dp).padding(start = 8.dp), paso)
                ConSimbolos(texto, paso, Modifier.weight(1f))
            }
        }
    }
    if (r.nivel == Nivel.NADA && r.cartas.size > 1) ConTitulo("Para decidirlo entre todos:", "mirad si lo que ha pasado es justo lo que nombra cada carta.", normal)
    r.nota?.let { nota ->
        if (nota.startsWith("Ojo:")) ConTitulo("Ojo:", nota.removePrefix("Ojo:").trim(), normal) else ConSimbolos(nota, normal, Modifier)
    }
    for (a in r.aclaraciones) ConTitulo("Aclaración oficial, en inglés:", "“$a”", normal)
    if (r.parecidas.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText("Quizá preguntabas", style = letra(18, color = papel.suave, linea = 24))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (p in r.parecidas.take(3)) Pastilla(p.pregunta, papel.ficha, peso = FontWeight.Medium, tinta = papel.tinta) { vm.elegir(p) }
        }
    }
}

@Composable
private fun ConTitulo(titulo: String, texto: String, estilo: TextStyle) = ConSimbolos(texto, estilo, Modifier, delante = "$titulo ")

private val COLOR_GRUPO = mapOf("rojo" to ROJO, "azul" to AZUL)

/** Cómo se reparte el daño del ejemplo, a cuadros. */
@Composable
private fun Ejemplo(ejemplo: Reparto, papel: Papel) = FlowRow(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(papel.ficha).padding(18.dp, 14.dp),
    Arrangement.spacedBy(22.dp),
    Arrangement.spacedBy(10.dp),
) {
    BasicText(ejemplo.titulo, Modifier.fillMaxWidth(), letra(19, color = papel.tinta, linea = 25))
    for (g in ejemplo.grupos) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(g.cuantos) { Box(Modifier.size(46.dp).casilla(Color(COLOR_GRUPO[g.color] ?: PLOMO), 14f, filo = 0.4f)) }
        }
        BasicText(g.texto, style = letra(20, FontWeight.ExtraBold, papel.tinta, 25))
    }
}

/** En español hay cartas a las que les falta el salto de línea entre dos habilidades: «vidas.)Los artefactos…». */
private val PEGADAS = Regex("(?<=[.)])(?=\\p{Lu})")

/** El texto de una carta. En español si lo hay; al tocarla, en inglés, que es el que manda. */
@Composable
private fun Ficha(carta: Carta, papel: Papel, modifier: Modifier) {
    val traducida = carta.caras.any { it.textoEs != null }
    var ingles by remember(carta) { mutableStateOf(false) }
    val cambiar = if (traducida) Modifier.clickable(onClickLabel = if (ingles) "Ver en español" else "Ver en inglés") { ingles = !ingles } else Modifier
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(papel.ficha).then(cambiar).padding(start = 18.dp, top = 14.dp, end = 18.dp, bottom = 16.dp)) {
        carta.caras.forEachIndexed { i, c ->
            val es = !ingles
            BasicText((if (es) c.nombreEs else null) ?: c.nombre, Modifier.padding(top = if (i > 0) 14.dp else 0.dp), letra(22, FontWeight.ExtraBold, papel.tinta, 26))
            val medidas = if (c.fuerza != null && c.resistencia != null) " · ${c.fuerza}/${c.resistencia}" else ""
            BasicText(((if (es) c.tipoEs else null) ?: c.tipo) + medidas, style = letra(18, color = papel.suave, linea = 24))
            val texto = (if (es) c.textoEs?.replace(PEGADAS, "\n") else null) ?: c.texto
            if (texto.isNotEmpty()) ConSimbolos(texto, letra(20, color = papel.tinta, linea = 26), Modifier.padding(top = 8.dp))
        }
        if (traducida) BasicText(if (ingles) "Toca para verla en español" else "Toca para verla en inglés", Modifier.padding(top = 8.dp), letra(17, color = papel.suave, linea = 22))
    }
}

/** Las reglas en las que se basa. Al tocar una sale su texto. */
@Composable
private fun Reglas(ui: UiArbitro, r: Respuesta, papel: Papel, vm: ArbitroViewModel) {
    if (r.citas.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ui.regla?.let { abierta ->
            Column(Modifier.fillMaxWidth().heightIn(max = 250.dp).clip(RoundedCornerShape(18.dp)).background(papel.ficha).verticalScroll(rememberScrollState()).padding(18.dp, 12.dp)) {
                BasicText("Regla ${abierta.cita.ahora ?: abierta.cita.numero}, en inglés", style = letra(18, color = papel.suave, linea = 24))
                BasicText(abierta.texto ?: "Descarga el reglamento para leerla aquí.", style = letra(20, color = papel.tinta, linea = 27))
            }
        }
        BasicText(if (r.nivel == Nivel.NADA) "Reglas que pueden ayudar" else "Reglas en las que se basa", style = letra(18, color = papel.suave, linea = 24))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (cita in r.citas) {
                Box(
                    Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(papel.ficha)
                        .clickable(role = Role.Button) { vm.verRegla(cita) }.padding(18.dp, 6.dp),
                    Alignment.Center,
                ) { NumeroYTitulo(cita.ahora ?: cita.numero, cita.titulo, papel.tinta) }
            }
        }
    }
}

@Composable
fun NumeroYTitulo(numero: String, titulo: String, tinta: Long) = BasicText(
    buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append(numero) }
        append(" $titulo")
    },
    style = letra(20, color = tinta, linea = 26),
)

private val GIRAR = camino("M8 18a9 9 0 1 1 5 7M8 18l-4-5M8 18l6-3")
private val TRAZOS_MANA = MANAS.map { camino(it.second) }
private const val LETRAS_MANA = "WUBRGC"
private const val GRIS_SIMBOLO = 0xFFC9C4B8

/** Un texto con los símbolos de las cartas dibujados: «{2}{W}, {T}». [delante] va en negrita. */
@Composable
fun ConSimbolos(texto: String, estilo: TextStyle, modifier: Modifier, delante: String = "") {
    val simbolos = remember(texto) { SIMBOLO.findAll(texto).map { it.groupValues[1] }.toSet() }
    BasicText(
        buildAnnotatedString {
            if (delante.isNotEmpty()) withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append(delante) }
            var desde = 0
            for (m in SIMBOLO.findAll(texto)) {
                append(texto, desde, m.range.first)
                appendInlineContent(m.groupValues[1], paraLeer(m.value))
                desde = m.range.last + 1
            }
            append(texto, desde, texto.length)
        },
        modifier,
        estilo,
        inlineContent = simbolos.associateWith { s ->
            InlineTextContent(Placeholder(1.08.em, 1.em, PlaceholderVerticalAlign.TextCenter)) { Simbolo(s) }
        },
    )
}

@Composable
private fun Simbolo(cual: String) {
    val mana = LETRAS_MANA.indexOf(cual).takeIf { cual.length == 1 && it >= 0 }
    // «W/B» se paga con cualquiera de los dos; «2/W», con dos o con blanco; «W/P», con blanco o con dos vidas.
    val mitades = cual.split('/').filter { it != "P" }.map { p -> LETRAS_MANA.indexOf(p).let { if (p.length == 1 && it >= 0) MANAS[it].first else GRIS_SIMBOLO } }
    val letrero = if ('/' in cual) cual.split('/').firstOrNull { it == "P" || it.toIntOrNull() != null }.orEmpty() else cual
    Box(Modifier.fillMaxSize().padding(end = 1.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radio = size.minDimension / 2
            val esquina = Offset(center.x - radio, center.y - radio)
            mitades.forEachIndexed { i, color -> drawArc(Color(color), 135f + 180f * i, 360f / mitades.size, true, esquina, Size(2 * radio, 2 * radio)) }
            val trazo = if (mana != null) TRAZOS_MANA[mana] else if (cual == "T") GIRAR else return@Canvas
            val lado = radio * 1.3f
            drawContext.canvas.save()
            drawContext.canvas.translate(center.x - lado / 2, center.y - lado / 2)
            scale(lado / 32f, Offset.Zero) {
                if (mana != null) drawPath(trazo, Color(PLOMO)) else drawPath(trazo, Color(PLOMO), style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            drawContext.canvas.restore()
        }
        if (mana == null && cual != "T" && letrero.isNotEmpty()) Linea(letrero, letra(if (letrero.length > 1) 11 else 15, FontWeight.ExtraBold, PLOMO))
    }
}
