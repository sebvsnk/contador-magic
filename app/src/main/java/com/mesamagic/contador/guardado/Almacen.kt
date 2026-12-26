package com.mesamagic.contador.guardado

import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.Reciente
import com.mesamagic.contador.juego.con
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.historial
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

private const val VERSION = 1

@Serializable
private data class Sobre(val version: Int, val partida: Partida)

/**
 * Lo que se elige una vez y vale para todas las partidas. [vertical]: cómo se pone la mesa de dos jugadores.
 * [haciaAbajo]: si en la de más miran todos hacia el mismo lado, y [enUnaFila], si además van todos en una sola fila.
 */
@Serializable
data class Ajustes(
    val ilustraciones: Boolean = true,
    val vertical: Boolean = true,
    val haciaAbajo: Boolean = false,
    val enUnaFila: Boolean = false,
)

/** La partida en curso y la anterior, cada una en su archivo. Debe usarse desde un solo hilo. */
class Almacen(private val carpeta: File) {
    private val actual = File(carpeta, "partida.json")
    private val anterior = File(carpeta, "anterior.json")
    private val ajustes = File(carpeta, "ajustes.json")
    private val recientes = File(carpeta, "recientes.json")
    private val mazos = File(carpeta, "mazos.json")

    /** Solo existe a mitad de un intercambio: la partida que va a pasar a ser la anterior. */
    private val cambio = File(carpeta, "cambio.json")

    /** Se llama al abrir la app. */
    fun leer(): Partida? {
        terminarCambio()
        return leer(actual)
    }

    fun guardar(p: Partida) = escribir(actual, p.texto())

    /** La partida en curso pasa a ser la anterior. */
    fun archivar() {
        if (actual.exists()) mover(actual, anterior)
    }

    /** Si faltan o no se entienden, los de fábrica. */
    fun leerAjustes(): Ajustes = try {
        Json.decodeFromString(ajustes.readText())
    } catch (_: IOException) {
        Ajustes()
    } catch (_: IllegalArgumentException) {
        Ajustes()
    }

    fun guardarAjustes(a: Ajustes) = escribir(ajustes, Json.encodeToString(a))

    /** Los comandantes jugados hace poco. Mientras no haya archivo, los de las dos partidas; si no se entiende, ninguno. */
    fun leerRecientes(): List<Reciente> = try {
        if (recientes.exists()) Json.decodeFromString(recientes.readText())
        else listOfNotNull(leer(anterior), leer(actual)).fold(emptyList()) { r, p -> r.con(p.config) }
    } catch (_: IOException) {
        emptyList()
    } catch (_: IllegalArgumentException) {
        emptyList()
    }

    fun guardarRecientes(r: List<Reciente>) = escribir(recientes, Json.encodeToString(r))

    /** Los han guardado a propósito: si el archivo no se entiende, se aparta en vez de escribir encima. */
    fun leerMazos(): List<Reciente> = try {
        if (mazos.exists()) Json.decodeFromString(mazos.readText()) else emptyList()
    } catch (_: IOException) {
        emptyList()
    } catch (_: IllegalArgumentException) {
        apartar(mazos)
        emptyList()
    }

    fun guardarMazos(m: List<Reciente>) = escribir(mazos, Json.encodeToString(m))

    fun hayAnterior(): Boolean = anterior.exists()

    /** Intercambia las dos partidas y devuelve la recuperada. En todo momento las dos están enteras en el disco. */
    fun recuperarAnterior(): Partida? {
        val recuperada = leer(anterior) ?: return null
        val enCurso = leer(actual)
        if (enCurso != null) escribir(cambio, enCurso.texto())
        mover(anterior, actual)
        terminarCambio()
        return recuperada
    }

    /** Si aún hay una anterior, el intercambio no llegó a hacerse y la copia sobra. */
    private fun terminarCambio() {
        if (!cambio.exists()) return
        if (anterior.exists()) {
            cambio.delete()
            return
        }
        try {
            mover(cambio, anterior)
        } catch (_: IOException) {
            // La recuperada ya está en su sitio. La otra sigue en su copia y se colocará al volver a abrir.
        }
    }

    /** Un archivo que no se entiende se aparta con otro nombre: la app debe abrir igualmente. */
    private fun leer(archivo: File): Partida? {
        if (!archivo.exists()) return null
        return try {
            val sobre = Json.decodeFromString<Sobre>(archivo.readText())
            require(sobre.version == VERSION) { "Versión ${sobre.version} desconocida" }
            // Calcularla entera descarta también las que están bien escritas pero son imposibles.
            sobre.partida.also { it.estado(); it.historial() }
        } catch (_: RuntimeException) {
            apartar(archivo)
            null
        }
    }

    private fun apartar(archivo: File) = mover(archivo, File(carpeta, "${archivo.nameWithoutExtension}-rota.json"))

    private fun Partida.texto() = Json.encodeToString(Sobre(VERSION, this))

    /** Se escribe aparte y se cambia de golpe: un corte de batería deja la versión vieja o la nueva entera. */
    private fun escribir(archivo: File, texto: String) {
        val temporal = File(carpeta, "${archivo.name}.tmp")
        FileOutputStream(temporal).use {
            it.write(texto.toByteArray())
            it.fd.sync()
        }
        mover(temporal, archivo)
    }

    private fun mover(de: File, a: File) {
        Files.move(de.toPath(), a.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
    }
}
