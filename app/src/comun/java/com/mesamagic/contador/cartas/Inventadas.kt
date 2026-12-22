package com.mesamagic.contador.cartas

import com.mesamagic.contador.juego.Arte
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList

/** Cartas que no existen, con la forma de las respuestas de Scryfall. Las de verdad no van en el repositorio. */
fun idCarta(n: Int) = "00000000-0000-4000-8000-%012d".format(n)

fun arte(n: Int) = Arte(idCarta(n), urlArte(n), "Artista $n")

private fun urlArte(n: Int) = "https://imagenes.invalid/art_crop/${idCarta(n)}.jpg?17"

private fun imagenes(n: Int) = """"image_uris":{"small":"https://imagenes.invalid/small/$n.jpg","art_crop":"${urlArte(n)}"}"""

fun carta(n: Int, nombre: String, idioma: String = "en", impreso: String? = null, estado: String = "highres_scan") = """
    {"object":"card","id":"${idCarta(n)}","name":"$nombre",${impreso?.let { "\"printed_name\":\"$it\"," }.orEmpty()}
    "lang":"$idioma","layout":"normal","image_status":"$estado",${imagenes(n)},"cmc":4.0,"artist":"Artista $n"}"""

fun cartaDeDosCaras(n: Int, delante: String, detras: String) = """
    {"object":"card","id":"${idCarta(n)}","name":"$delante // $detras","lang":"en","layout":"modal_dfc",
    "image_status":"highres_scan","artist":"Artista $n & Otro","card_faces":[
    {"object":"card_face","name":"$delante","artist":"Artista $n",${imagenes(n)}},
    {"object":"card_face","name":"$detras","artist":"Otro",${imagenes(n + 1)}}]}"""

fun pagina(vararg cartas: String) = Respuesta(
    200,
    """{"object":"list","total_cards":${cartas.size},"has_more":false,"data":[${cartas.joinToString()}]}""".toByteArray(),
)

val PAGINA_DE_ACCESO = Respuesta(200, "<html><body>Acepta las condiciones del wifi</body></html>".toByteArray())

/** Apunta lo que se le pide. Con [cortada] se comporta como sin conexión. */
class RedFalsa(var responder: (String) -> Respuesta) : Red {
    val pedidas = CopyOnWriteArrayList<String>()

    @Volatile var cortada = false

    override fun pedir(url: String): Respuesta {
        pedidas += url
        if (cortada) throw IOException("Sin conexión")
        return responder(url)
    }
}
