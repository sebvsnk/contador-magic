package com.mesamagic.contador.mesa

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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.juego.Reciente

private const val SECUNDARIO = 0xFFB9B4A8

private val Busqueda.aviso: String
    get() = when (fase) {
        Fase.RECIENTES -> "Jugados hace poco. Toca el tuyo o escribe otro."
        Fase.BUSCANDO -> "Buscando…"
        Fase.SIN_RED -> "No hay conexión con Scryfall. Puedes empezar igualmente, sin ilustración."
        Fase.HECHA ->
            if (candidatos.isEmpty()) "No hay ningún comandante con ese nombre. Prueba con menos letras o en inglés."
            else "Toca el tuyo."
    }

/**
 * Las cartas que casan con lo escrito o, si aún no se ha escrito, los [recientes]. Tapa la columna de los formatos, que
 * el teclado deja a la vista.
 */
@Composable
fun Candidatos(
    busqueda: Busqueda,
    recientes: List<Reciente>,
    conIlustraciones: Boolean,
    quien: String,
    galeria: Galeria,
    alElegir: (Reciente) -> Unit,
    alCerrar: () -> Unit,
    modifier: Modifier,
) = Column(
    modifier.background(Color(PLOMO)).padding(start = 48.dp, top = 28.dp, end = 28.dp).testTag("candidatos"),
    Arrangement.spacedBy(12.dp),
) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Linea("Comandante de $quien", letra(24, FontWeight.ExtraBold), Modifier.weight(1f))
        Boton(if (busqueda.fase == Fase.RECIENTES) "Cerrar" else "Sin ilustración", alCerrar)
    }
    BasicText(
        busqueda.aviso,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        letra(18, linea = 23),
    )
    // Con otras cartas, la lista vuelve a empezar por arriba.
    if (busqueda.fase != Fase.RECIENTES) key(busqueda.candidatos) {
        LazyColumn(Modifier.weight(1f).testTag("cartas"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(busqueda.candidatos) { Fila(it, galeria) { alElegir(Reciente(it.nombre, it.arte)) } }
        }
    } else LazyVerticalGrid(
        GridCells.Fixed(2),
        Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(recientes) { r ->
            Jugado(r, r.arte?.takeIf { conIlustraciones }?.let { galeria.miniatura(it) }) { alElegir(r) }
        }
    }
}

private val SOMBRA_NOMBRE = Brush.verticalGradient(0f to Color(PLOMO).copy(alpha = 0.1f), 0.75f to Color(PLOMO).copy(alpha = 0.85f))

/** Uno de los jugados hace poco: su ilustración, con el nombre encima. */
@Composable
private fun Jugado(reciente: Reciente, cuadro: Cuadro?, alElegir: () -> Unit) = Box(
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
    Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 10.dp, vertical = 7.dp)) {
        BasicText(
            reciente.comandante,
            style = letra(18, FontWeight.ExtraBold, CREMA, 20),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (cuadro != null) Linea(cuadro.artista, letra(14, color = CREMA, linea = 17))
    }
}

@Composable
private fun Fila(candidato: Candidato, galeria: Galeria, alElegir: () -> Unit) = Row(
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
}
