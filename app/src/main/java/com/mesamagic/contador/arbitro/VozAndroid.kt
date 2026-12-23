package com.mesamagic.contador.arbitro

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

private const val SILENCIO_MS = 5000L

/** Lo que se espera a que el motor diga qué idiomas tiene. */
private const val CONSULTA_MS = 3000L

/** Al soltarlo, el motor aguanta un poco por si se vuelve a preguntar. */
private const val GUARDADO_MS = 10_000L
private const val REINTENTO_MS = 500L

/**
 * El dictado de Android. Usa el mismo motor para mirar los idiomas y para escuchar: si se suelta uno
 * mientras otro empieza, Android corta los dos.
 */
class DictadoAndroid(private val contexto: Context) : Dictado {
    private val principal = Handler(Looper.getMainLooper())
    private var motor: SpeechRecognizer? = null
    private var deInternet = false
    private var idioma = preferido(emptyList())

    /** Cambia cada vez que se empieza o se deja de escuchar: lo que llega tarde no cuenta. */
    private var turno = 0
    private var oyendo = false

    override val permitido get() = contexto.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun motor(conInternet: Boolean): SpeechRecognizer {
        principal.removeCallbacksAndMessages(null)
        motor?.let { if (deInternet == conInternet) return it }
        destruir()
        deInternet = conInternet
        return (if (conInternet) SpeechRecognizer.createSpeechRecognizer(contexto) else SpeechRecognizer.createOnDeviceSpeechRecognizer(contexto))
            .also { motor = it }
    }

    private fun destruir() {
        motor?.destroy()
        motor = null
    }

    override fun mirar(alSaber: (Oido) -> Unit) {
        val sinDentro = if (SpeechRecognizer.isRecognitionAvailable(contexto)) Oido.INTERNET else Oido.NINGUNO
        if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(contexto)) return alSaber(sinDentro)
        soltar()
        val este = turno
        fun saber(oido: Oido) {
            if (este != turno) return
            soltar()
            alSaber(oido)
        }
        motor(conInternet = false).checkRecognitionSupport(intento(emptyList()), contexto.mainExecutor, object : RecognitionSupportCallback {
            override fun onSupportResult(s: RecognitionSupport) {
                val (cuales, oido) = listOf(
                    s.installedOnDeviceLanguages to Oido.LISTO,
                    s.pendingOnDeviceLanguages to Oido.DESCARGANDO,
                    s.supportedOnDeviceLanguages to Oido.DESCARGABLE,
                ).firstOrNull { (idiomas, _) -> idiomas.any(::esEspanol) } ?: (emptyList<String>() to sinDentro)
                idioma = preferido(cuales.filter(::esEspanol))
                saber(oido)
            }

            // Hay motores que no saben decirlo: se prueba, y si no tiene español lo dirá al escuchar.
            override fun onError(codigo: Int) = saber(Oido.LISTO)
        })
        principal.postDelayed({ saber(Oido.LISTO) }, CONSULTA_MS)
    }

    override fun bajar() {
        soltar()
        motor(conInternet = false).triggerModelDownload(intento(emptyList()))
        soltar()
    }

    override fun escuchar(conInternet: Boolean, pistas: List<String>, oyente: Oyente) {
        soltar()
        empezar(conInternet, pistas, oyente, reintentar = true)
    }

    private fun empezar(conInternet: Boolean, pistas: List<String>, oyente: Oyente, reintentar: Boolean) {
        val este = ++turno
        val dicho = Dicho()
        fun acabar(texto: String, fallo: Fallo?) {
            if (este != turno) return
            oyendo = false
            soltar()
            oyente.acaba(texto, fallo)
        }
        val motor = motor(conInternet)
        motor.setRecognitionListener(object : RecognitionListener {
            override fun onPartialResults(datos: Bundle?) {
                if (este == turno) datos.mejor()?.let { oyente.oye(dicho.oye(it)) }
            }

            override fun onResults(datos: Bundle?) = (datos.mejor()?.let(dicho::oye) ?: dicho.todo).let { acabar(it, if (it.isEmpty()) Fallo.NADA else null) }

            override fun onError(codigo: Int) {
                if (este != turno) return
                Log.w("Dictado", "error $codigo, idioma $idioma, internet $conInternet")
                if (!reintentar || dicho.todo.isNotEmpty() || codigo !in CORTES) return acabar(dicho.todo, fallo(codigo))
                destruir()
                principal.postDelayed({ if (este == turno) empezar(conInternet, pistas, oyente, reintentar = false) }, REINTENTO_MS)
            }

            // Va más o menos de -2 a 10 decibelios.
            override fun onRmsChanged(nivel: Float) {
                if (este == turno) oyente.nivel(((nivel + 2) / 12).coerceIn(0f, 1f))
            }

            override fun onBeginningOfSpeech() = dicho.empieza()
            override fun onReadyForSpeech(datos: Bundle?) = Unit
            override fun onBufferReceived(datos: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(tipo: Int, datos: Bundle?) = Unit
        })
        oyendo = true
        motor.startListening(intento(pistas).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, !conInternet))
    }

    override fun terminar() {
        if (oyendo) motor?.stopListening()
    }

    override fun soltar() {
        turno++
        principal.removeCallbacksAndMessages(null)
        if (oyendo) motor?.cancel()
        oyendo = false
        if (motor != null) principal.postDelayed(::destruir, GUARDADO_MS)
    }

    private fun intento(pistas: List<String>) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        // Quien pregunta se para a pensar o a leer una carta.
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, SILENCIO_MS)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, SILENCIO_MS)
        if (pistas.isNotEmpty()) putStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS, ArrayList(pistas))
    }

    /** El español de la tablet, si lo hay; si no, cualquiera. */
    private fun preferido(hay: List<String>): String {
        val suyo = Locale.getDefault().toLanguageTag().takeIf(::esEspanol)
        return listOfNotNull(suyo, "es-ES", "es-US").firstOrNull { it in hay } ?: hay.firstOrNull() ?: suyo ?: "es-ES"
    }

    private fun esEspanol(idioma: String) = idioma == "es" || idioma.startsWith("es-")

    private fun Bundle?.mejor() = this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }

    private fun fallo(codigo: Int) = when (codigo) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> Fallo.NADA
        SpeechRecognizer.ERROR_AUDIO, SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> Fallo.MICROFONO
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> Fallo.SIN_RED
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> Fallo.SIN_IDIOMA
        else -> Fallo.OTRO
    }

    private companion object {
        /** El motor estaba ocupado o se ha cerrado: a la segunda suele ir. */
        val CORTES = setOf(SpeechRecognizer.ERROR_CLIENT, SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_SERVER_DISCONNECTED)
    }
}

/** La voz de Android. Se prepara la primera vez que se usa. */
class LecturaAndroid(private val contexto: Context) : Lectura {
    private val principal = Handler(Looper.getMainLooper())
    private var motor: TextToSpeech? = null
    private var lista = false
    private var pendiente: Pair<String, () -> Unit>? = null
    private var alAcabar: () -> Unit = {}
    private var turno = 0

    override fun leer(texto: String, alAcabar: () -> Unit) {
        if (lista) return decir(texto, alAcabar)
        pendiente = texto to alAcabar
        if (motor == null) motor = TextToSpeech(contexto) { estado -> principal.post { preparar(estado == TextToSpeech.SUCCESS) } }
    }

    private fun preparar(bien: Boolean) {
        val motor = motor ?: return
        val (texto, alAcabar) = pendiente ?: (null to {})
        pendiente = null
        if (!bien || motor.setLanguage(Locale.forLanguageTag("es-ES")) < TextToSpeech.LANG_AVAILABLE) {
            soltar()
            return alAcabar()
        }
        // Mejor una voz que no necesite internet.
        motor.voices?.filter { it.locale.language == "es" && !it.isNetworkConnectionRequired }?.maxByOrNull { it.quality }?.let { motor.voice = it }
        motor.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String) = Unit
            override fun onDone(id: String) = fin(id)
            @Deprecated("Android aún la llama")
            override fun onError(id: String) = fin(id)
            override fun onError(id: String, codigo: Int) = fin(id)
        })
        lista = true
        if (texto != null) decir(texto, alAcabar)
    }

    private fun fin(id: String) {
        principal.post { if (id == "$turno") alAcabar() }
    }

    private fun decir(texto: String, alAcabar: () -> Unit) {
        this.alAcabar = alAcabar
        motor?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "${++turno}")
    }

    override fun callar() {
        pendiente = null
        turno++
        motor?.stop()
    }

    override fun soltar() {
        motor?.shutdown()
        motor = null
        lista = false
        pendiente = null
    }
}
