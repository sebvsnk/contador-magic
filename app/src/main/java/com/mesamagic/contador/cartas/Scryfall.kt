package com.mesamagic.contador.cartas

import com.mesamagic.contador.juego.Arte
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.URLEncoder

/** Con menos letras, la búsqueda devuelve media colección. */
const val MIN_LETRAS = 3

/** Scryfall admite dos búsquedas por segundo. */
private const val ENTRE_BUSQUEDAS_MS = 550L
private const val MAX_CANDIDATOS = 20

data class Candidato(val nombre: String, val arte: Arte)

/** Busca comandantes de uno en uno y sin repetir lo ya buscado. [ahora] va en milisegundos y nunca retrocede. */
class Scryfall(private val red: Red, private val io: CoroutineDispatcher, private val ahora: () -> Long) {
    private val turno = Mutex()
    private var libre = 0L
    private val buscadas = HashMap<String, List<Candidato>>()

    /** Los más jugados primero. Lanza [IOException] si no hay conexión o no contesta Scryfall. */
    suspend fun buscar(texto: String): List<Candidato> {
        val consulta = palabras(texto).lowercase()
        if (consulta.isEmpty()) return emptyList()
        return turno.withLock {
            buscadas[consulta] ?: pedir(consulta).also { buscadas[consulta] = it }
        }
    }

    private suspend fun pedir(consulta: String): List<Candidato> {
        delay(libre - ahora())
        try {
            return withContext(io) {
                val q = URLEncoder.encode("$consulta is:commander lang:any", "UTF-8")
                val r = red.pedir("https://api.scryfall.com/cards/search?q=$q&unique=cards&order=edhrec")
                when (r.codigo) {
                    200 -> candidatos(r.cuerpo.decodeToString())
                    404 -> emptyList()
                    else -> throw IOException("Scryfall ha respondido ${r.codigo}")
                }
            }
        } finally {
            libre = ahora() + ENTRE_BUSQUEDAS_MS
        }
    }
}

private val SEPARA = Regex("[^\\p{L}\\p{N}-]+")
private val OPERADORES = setOf("and", "or")

/**
 * Lo escrito, sin nada que Scryfall entienda como sintaxis: un guion delante, por ejemplo, pide todas las demás
 * cartas. Va sin comillas ni apóstrofos porque así «yshtola» encuentra «Y'shtola».
 */
fun palabras(texto: String): String = texto.replace(Regex("['’]"), "")
    .split(SEPARA)
    .map { it.trim('-') }
    .filter { it.isNotEmpty() && it.lowercase() !in OPERADORES }
    .joinToString(" ")

@Serializable
private class Pagina(val data: List<Carta>)

@Serializable
private class Carta(
    val id: String,
    val name: String,
    val lang: String,
    @SerialName("printed_name") val impreso: String? = null,
    val artist: String? = null,
    @SerialName("image_status") val estado: String,
    @SerialName("image_uris") val imagenes: Imagenes? = null,
    @SerialName("card_faces") val caras: List<Cara> = emptyList(),
)

@Serializable
private class Cara(
    val name: String,
    @SerialName("printed_name") val impreso: String? = null,
    val artist: String? = null,
    @SerialName("image_uris") val imagenes: Imagenes? = null,
)

@Serializable
private class Imagenes(@SerialName("art_crop") val arte: String)

private val formato = Json { ignoreUnknownKeys = true }
private val CON_IMAGEN = setOf("lowres", "highres_scan")
private val ID = Regex("[0-9a-f-]{36}")

private fun candidatos(json: String): List<Candidato> = try {
    formato.decodeFromString<Pagina>(json).data.mapNotNull { it.candidato() }.take(MAX_CANDIDATOS)
} catch (e: IllegalArgumentException) {
    // La página de acceso de un wifi también responde 200.
    throw IOException("La respuesta no es de Scryfall", e)
}

private fun Carta.candidato(): Candidato? {
    val cara = caras.firstOrNull()
    val url = (imagenes ?: cara?.imagenes)?.arte
    // El id da nombre a un archivo: no puede traer otra cosa.
    if (url == null || estado !in CON_IMAGEN || !ID.matches(id)) return null
    val nombre = (if (lang == "es") cara?.impreso ?: impreso else null) ?: cara?.name ?: name
    return Candidato(nombre, Arte(id, url, cara?.artist ?: artist.orEmpty()))
}
