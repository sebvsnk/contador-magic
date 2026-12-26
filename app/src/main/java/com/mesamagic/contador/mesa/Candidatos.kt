package com.mesamagic.contador.mesa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.Busqueda
import com.mesamagic.contador.Fase
import com.mesamagic.contador.cartas.Candidato
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.DORADO
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.juego.Reciente
import com.mesamagic.contador.juego.tiene

private const val SECUNDARIO = 0xFFB9B4A8

private fun Busqueda.aviso(hayMazos: Boolean): String = when (fase) {
    Fase.RECIENTES -> if (hayMazos) "Toca un mazo o escribe otro comandante." else "Jugados hace poco. La estrella guarda el mazo."
    Fase.BUSCANDO -> "Buscando…"
    Fase.SIN_RED -> "No hay conexión con Scryfall. Puedes empezar igualmente, sin ilustración."
    Fase.HECHA ->
        if (candidatos.isEmpty()) "No hay ningún comandante con ese nombre. Prueba con menos letras o en inglés."
        else "Toca el tuyo. La estrella guarda el mazo."
}

/**
 * Las cartas que casan con lo escrito o, si aún no se ha escrito, los [mazos] guardados y los [recientes]. Tapa la
 * columna de los formatos, que el teclado deja a la vista.
 */
@Composable
fun Candidatos(
    busqueda: Busqueda,
    mazos: List<Reciente>,
    recientes: List<Reciente>,
    conIlustraciones: Boolean,
    quien: String,
    galeria: Galeria,
    alElegir: (Reciente) -> Unit,
    alGuardar: (Reciente, Boolean) -> Unit,
    alCerrar: () -> Unit,
    modifier: Modifier,
) = Column(
    modifier.background(Color(PLOMO)).padding(start = 48.dp, top = 28.dp, end = 28.dp).testTag("candidatos"),
    Arrangement.spacedBy(12.dp),
) {
    val eligiendo = busqueda.fase == Fase.RECIENTES
    // Los que había al abrirla: al tocar una estrella, nada se mueve de debajo del dedo, y se puede volver a tocar.
    val guardados = remember(busqueda.jugador, eligiendo) { mazos }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Linea("Comandante de $quien", letra(24, FontWeight.ExtraBold), Modifier.weight(1f))
        Boton(if (eligiendo) "Cerrar" else "Sin ilustración", alCerrar)
    }
    BasicText(
        busqueda.aviso(guardados.isNotEmpty()),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        letra(18, linea = 23),
    )
    // Con otras cartas, la lista vuelve a empezar por arriba.
    if (!eligiendo) key(busqueda.candidatos) {
        LazyColumn(Modifier.weight(1f).testTag("cartas"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(busqueda.candidatos) {
                val r = Reciente(it.nombre, it.arte)
                Fila(it, galeria, mazos.tiene(it.nombre), { si -> alGuardar(r, si) }) { alElegir(r) }
            }
        }
    } else LazyVerticalGrid(
        GridCells.Fixed(2),
        Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        fun parte(titulo: String, estos: List<Reciente>) {
            if (guardados.isNotEmpty() && estos.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                Linea(titulo, letra(18, FontWeight.ExtraBold, linea = 24))
            }
            items(estos) { r ->
                val cuadro = r.arte?.takeIf { conIlustraciones }?.let { galeria.miniatura(it) }
                Mazo(r, cuadro, mazos.tiene(r.comandante), { si -> alGuardar(r, si) }) { alElegir(r) }
            }
        }
        parte("Mazos guardados", guardados)
        parte("Jugados hace poco", recientes.filterNot { guardados.tiene(it.comandante) })
    }
}

private val ESTRELLA = camino("M16 3.5L19.8 11.8L28.8 12.8L22.1 18.9L24 27.8L16 23.3L8 27.8L9.9 18.9L3.2 12.8L12.2 11.8Z")

/** Llena si el mazo está guardado. */
@Composable
private fun Estrella(comandante: String, guardado: Boolean, modifier: Modifier, alTocar: (Boolean) -> Unit) = Canvas(
    modifier
        .size(48.dp)
        .clickable(role = Role.Button) { alTocar(!guardado) }
        .semantics { contentDescription = if (guardado) "Quitar $comandante de los mazos" else "Guardar $comandante en los mazos" },
) {
    enUnidades {
        translate(11f, 11f) {
            scale(26 / 32f, Offset.Zero) {
                drawPath(ESTRELLA, Color(PLOMO), 0.75f, Stroke(6f, join = StrokeJoin.Round))
                if (guardado) drawPath(ESTRELLA, Color(DORADO))
                drawPath(ESTRELLA, Color(if (guardado) DORADO else CREMA), style = Stroke(2.4f, join = StrokeJoin.Round))
            }
        }
    }
}

private val SOMBRA_NOMBRE = Brush.verticalGradient(0f to Color(PLOMO).copy(alpha = 0.1f), 0.75f to Color(PLOMO).copy(alpha = 0.85f))

/** Un mazo guardado o jugado hace poco: la ilustración de su comandante, con el nombre encima. */
@Composable
private fun Mazo(
    reciente: Reciente,
    cuadro: Cuadro?,
    guardado: Boolean,
    alGuardar: (Boolean) -> Unit,
    alElegir: () -> Unit,
) = Box(
    Modifier
        .fillMaxWidth()
        .height(96.dp)
        .clip(Esquina)
        .background(Color(FONDO_OPCION))
        .clickable(role = Role.Button, onClick = alElegir)
        .semantics { contentDescription = "Elegir ${reciente.comandante}" },
) {
    if (cuadro != null) {
        Image(cuadro.imagen, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(SOMBRA_NOMBRE))
    }
    // Un nombre de dos líneas llega a la altura de la estrella.
    Column(Modifier.align(Alignment.BottomStart).padding(start = 10.dp, top = 7.dp, end = 42.dp, bottom = 7.dp)) {
        BasicText(
            reciente.comandante,
            style = letra(18, FontWeight.ExtraBold, CREMA, 20),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (cuadro != null) Linea(cuadro.artista, letra(14, color = CREMA, linea = 17))
    }
    Estrella(reciente.comandante, guardado, Modifier.align(Alignment.TopEnd), alGuardar)
}

@Composable
private fun Fila(candidato: Candidato, galeria: Galeria, guardado: Boolean, alGuardar: (Boolean) -> Unit, alElegir: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .height(82.dp)
        .clip(Esquina)
        .background(Color(FONDO_OPCION))
        .clickable(role = Role.Button, onClick = alElegir)
        .semantics { contentDescription = "Elegir ${candidato.nombre}" }
        .padding(6.dp),
    Arrangement.spacedBy(14.dp),
    Alignment.CenterVertically,
) {
    Box(Modifier.size(96.dp, 70.dp).clip(Esquina).background(Color(PLOMO))) {
        galeria.miniatura(candidato.arte)?.let { Image(it.imagen, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
    Column(Modifier.weight(1f)) {
        BasicText(
            candidato.nombre,
            style = letra(20, FontWeight.ExtraBold, CREMA, 23),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Linea(candidato.arte.artista, letra(16, color = SECUNDARIO, linea = 20))
    }
    Estrella(candidato.nombre, guardado, Modifier, alGuardar)
}
