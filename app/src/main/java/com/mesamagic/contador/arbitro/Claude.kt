package com.mesamagic.contador.arbitro

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Lo que se ha podido abrir. */
enum class Salida { APP, WEB, NADA }

/** Le pasa una pregunta a Claude fuera de esta app. Aquí no llega ni su respuesta ni nada de la cuenta. */
fun interface Claude {
    fun preguntar(texto: String): Salida
}

/** Abre la app oficial con la sesión que tenga la tablet o, si no está instalada, su web. */
class ClaudeAndroid(private val app: Context) : Claude {
    override fun preguntar(texto: String): Salida {
        // No hay una forma oficial de abrir un chat con la pregunta puesta: si no aparece, se pega.
        app.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Pregunta para Claude", texto))
        // Si no se abre de cero, puede añadirla a la conversación que hubiera a medias.
        val compartir = Intent(Intent.ACTION_SEND).setPackage(PAQUETE).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return if (abrir(compartir)) Salida.APP else if (abrir(Intent(Intent.ACTION_VIEW, Uri.parse(WEB)))) Salida.WEB else Salida.NADA
    }

    private fun abrir(que: Intent) = try {
        app.startActivity(que.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    private companion object {
        const val PAQUETE = "com.anthropic.claude"
        const val WEB = "https://claude.ai/new"
    }
}

/** La pregunta como se le hace a Claude: con el texto oficial de las cartas, para que no tenga que acordarse. */
fun paraClaude(r: Respuesta): String = buildString {
    append("Estamos jugando a Magic: The Gathering y tenemos una duda de reglas. ")
    append("Puede tener algún nombre mal escrito, porque se ha dictado:\n\n«${r.pregunta}»\n\n")
    val cartas = r.cartas.map { it.carta }.distinct()
    if (cartas.isNotEmpty()) append("Texto oficial de las cartas:\n\n")
    for (carta in cartas) {
        for (c in carta.caras) {
            append(listOfNotNull(c.nombre, c.nombreEs?.takeIf { it != c.nombre }?.let { "($it)" }, c.coste.ifEmpty { null }).joinToString(" "))
            append("\n${c.tipo}")
            if (c.fuerza != null && c.resistencia != null) append(" ${c.fuerza}/${c.resistencia}")
            if (c.texto.isNotEmpty()) append("\n${c.texto}")
            append("\n\n")
        }
    }
    append("Contesta en español y en corto: primero qué pasa y después los pasos, con el número de las reglas en las que te basas. ")
    append("Si no estás seguro o falta algún dato, dilo.")
}
