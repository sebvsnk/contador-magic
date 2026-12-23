package com.mesamagic.contador.arbitro

import com.mesamagic.contador.cartas.Descargas
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.zip.GZIPInputStream

internal const val PAGINA_REGLAS = "https://magic.wizards.com/en/rules"
internal const val VERSION_CARTAS = "https://mtgjson.com/api/v5/Meta.json"
internal const val ARCHIVO_CARTAS = "https://mtgjson.com/api/v5/AtomicCards.json.gz"

/** Por si la página cambia y no se encuentra el enlace: una edición que se sabe que está. */
private const val REGLAS_CONOCIDAS = "https://media.wizards.com/2026/downloads/MagicCompRules%2020261106.txt"
private val ENLACE = Regex("https://media\\.wizards\\.com/[^\"'<>]*?\\.txt")

private const val DIA_MS = 24 * 60 * 60 * 1000L
private const val MIRAR_CADA = 7 * DIA_MS
private const val CARTAS_CADA = 30 * DIA_MS
private const val MAX_PAGINA = 8 * 1024 * 1024

/** Lo que hay guardado y cuándo se miró. Las horas son de reloj, en milisegundos. */
@Serializable
private data class Guardado(
    val enlaceReglas: String? = null,
    val carpetaCartas: String? = null,
    val versionCartas: String? = null,
    val cartasDe: Long = 0,
    val mirado: Long = 0,
)

/**
 * El reglamento y las cartas descargados. Lo nuevo se prepara aparte y se cambia de golpe, así que una descarga que falla
 * deja lo que había. Todo bloquea y debe usarse desde un solo hilo, y lanza [IOException] si no se puede.
 */
class Biblioteca(
    private val carpeta: File,
    private val red: Descargas,
    private val reloj: () -> Long,
    private val minReglas: Int = 2500,
    private val minCartas: Int = 30_000,
) {
    private val archivoReglas = File(carpeta, "reglas.txt")
    private val archivoGuardado = File(carpeta, "guardado.json")
    private var guardado = leerGuardado()

    /** Nulo lo que falte o esté estropeado. */
    class Contenido(val reglas: Reglas?, val fichero: Fichero?) {
        val completo get() = reglas != null && fichero != null
    }

    fun abrir(): Contenido {
        // Lo que dejó a medias una descarga cortada, y las cartas de antes de la última actualización.
        carpeta.listFiles { f -> f.isDirectory && f.name != guardado.carpetaCartas }?.forEach { it.deleteRecursively() }
        return Contenido(leerReglas(), leerFichero())
    }

    /** Si aún no se ha descargado nunca. Es rápido, y no mira si lo que hay está bien. */
    fun falta() = guardado.carpetaCartas == null || guardado.enlaceReglas == null

    fun tocaMirar() = reloj() - guardado.mirado !in 0 until MIRAR_CADA

    /**
     * Descarga lo que falte o haya cambiado y devuelve solo lo nuevo. [todo] renueva también las cartas aunque no toque.
     * [avance] va de 0 a 1 y puede lanzar una excepción para cancelar.
     */
    fun actualizar(todo: Boolean, avance: (Float) -> Unit): Contenido {
        carpeta.mkdirs()
        avance(0f)
        val reglas = renovarReglas()
        avance(PARTE_REGLAS)
        val pasados = reloj() - guardado.cartasDe !in 0 until CARTAS_CADA
        val fichero = if (todo || pasados || reglas != null || guardado.carpetaCartas == null) renovarCartas(avance) else null
        guardar(guardado.copy(mirado = reloj()))
        avance(1f)
        return Contenido(reglas, fichero)
    }

    /** Nulo si ya se tienen las últimas. */
    private fun renovarReglas(): Reglas? {
        val hay = archivoReglas.exists() && guardado.enlaceReglas != null
        val enlace = ENLACE.find(leerTexto(PAGINA_REGLAS))?.value?.replace(" ", "%20")
            ?: if (hay) return null else REGLAS_CONOCIDAS
        if (hay && enlace == guardado.enlaceReglas) return null
        val texto = leerTexto(enlace)
        val reglas = Reglas(texto)
        if (reglas.cuantas < minReglas) throw IOException("Solo hay ${reglas.cuantas} reglas")
        escribir(archivoReglas, texto)
        guardar(guardado.copy(enlaceReglas = enlace))
        return reglas
    }

    /** Nulo si ya se tienen las últimas. */
    private fun renovarCartas(avance: (Float) -> Unit): Fichero? {
        val version = version(leerTexto(VERSION_CARTAS))
        val actual = guardado.carpetaCartas
        if (actual != null && version == guardado.versionCartas) {
            guardar(guardado.copy(cartasDe = reloj()))
            return null
        }
        val nueva = generateSequence(1) { it + 1 }.map { File(carpeta, "cartas-$it") }.first { !it.exists() }
        try {
            val descarga = red.abrir(ARCHIVO_CARTAS)
            val contado = Contado(descarga.flujo) { leidos ->
                if (descarga.largo > 0) avance(PARTE_REGLAS + (PARTE_BAJAR - PARTE_REGLAS) * leidos / descarga.largo)
            }
            GZIPInputStream(contado, 1 shl 16).reader().use { crearFichero(it, nueva, minCartas) }
            val fichero = Fichero(nueva)
            guardar(guardado.copy(carpetaCartas = nueva.name, versionCartas = version, cartasDe = reloj()))
            return fichero
        } catch (e: Throwable) {
            nueva.deleteRecursively()
            throw e
        }
    }

    private fun version(meta: String): String = try {
        Json.parseToJsonElement(meta).jsonObject.getValue("meta").jsonObject.getValue("version").jsonPrimitive.content
    } catch (e: RuntimeException) {
        throw IOException("No se entiende la versión de las cartas", e)
    }

    private fun leerTexto(url: String): String = red.abrir(url).flujo.use { flujo ->
        val bytes = flujo.readNBytes(MAX_PAGINA + 1)
        if (bytes.size > MAX_PAGINA) throw IOException("Es demasiado grande")
        bytes.decodeToString()
    }

    private fun leerReglas(): Reglas? = try {
        archivoReglas.takeIf { it.exists() }?.let { Reglas(it.readText()) }?.takeIf { it.cuantas >= minReglas }
    } catch (_: IOException) {
        null
    }

    private fun leerFichero(): Fichero? = try {
        guardado.carpetaCartas?.let { Fichero(File(carpeta, it)) }?.takeIf { it.entradas.size >= minCartas }
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null
    }

    private fun leerGuardado(): Guardado = try {
        Json.decodeFromString(archivoGuardado.readText())
    } catch (_: IOException) {
        Guardado()
    } catch (_: IllegalArgumentException) {
        Guardado()
    }

    private fun guardar(g: Guardado) {
        escribir(archivoGuardado, Json.encodeToString(g))
        guardado = g
    }

    private fun escribir(archivo: File, texto: String) {
        val temporal = File(carpeta, "${archivo.name}.tmp")
        temporal.writeText(texto)
        Files.move(temporal.toPath(), archivo.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
    }

    private companion object {
        /** Qué parte del trabajo está hecha tras las reglas y tras bajar las cartas; el resto es prepararlas. */
        const val PARTE_REGLAS = 0.03f
        const val PARTE_BAJAR = 0.92f
    }
}

/** Avisa de cuántos bytes se han leído, cada 100 000 más o menos. */
private class Contado(flujo: InputStream, private val alLeer: (Long) -> Unit) : FilterInputStream(flujo) {
    private var leidos = 0L
    private var avisados = 0L

    override fun read(): Int = super.read().also { if (it >= 0) sumar(1) }

    override fun read(b: ByteArray, desde: Int, cuantos: Int): Int = super.read(b, desde, cuantos).also { if (it > 0) sumar(it) }

    private fun sumar(n: Int) {
        leidos += n
        if (leidos - avisados < 100_000) return
        avisados = leidos
        alLeer(leidos)
    }
}
