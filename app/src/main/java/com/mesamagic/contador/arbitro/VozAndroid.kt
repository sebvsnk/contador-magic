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
import java.util.Locale

private const val SILENCIO_MS = 5000L

/** El dictado de Android. */
class DictadoAndroid(private val contexto: Context) : Dictado {
    private var motor: SpeechRecognizer? = null
    private var idioma = preferido(emptyList())

    override val permitido get() = contexto.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override fun mirar(alSaber: (Oido) -> Unit) {
        val hayNormal = SpeechRecognizer.isRecognitionAvailable(contexto)
        val sinDentro = if (hayNormal) Oido.INTERNET else Oido.NINGUNO
        if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(contexto)) return alSaber(sinDentro)
        val consulta = SpeechRecognizer.createOnDeviceSpeechRecognizer(contexto)
        fun saber(oido: Oido) {
            consulta.destroy()
            alSaber(oido)
        }
        consulta.checkRecognitionSupport(intento(emptyList()), contexto.mainExecutor, object : RecognitionSupportCallback {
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
    }

    override fun bajar() {
        val motor = SpeechRecognizer.createOnDeviceSpeechRecognizer(contexto)
        motor.triggerModelDownload(intento(emptyList()))
        motor.destroy()
    }

    override fun escuchar(conInternet: Boolean, pistas: List<String>, oyente: Oyente) {
        soltar()
        var ultimo = ""
        val nuevo = if (conInternet) SpeechRecognizer.createSpeechRecognizer(contexto) else SpeechRecognizer.createOnDeviceSpeechRecognizer(contexto)
        fun acabar(texto: String, fallo: Fallo?) {
            // Puede llegar tarde, cuando ya se está escuchando otra vez.
            if (motor !== nuevo) return
            soltar()
            oyente.acaba(texto, fallo)
        }
        motor = nuevo
        nuevo.setRecognitionListener(object : RecognitionListener {
            override fun onPartialResults(datos: Bundle?) {
                datos.mejor()?.let { ultimo = it; oyente.oye(it) }
            }

            override fun onResults(datos: Bundle?) = (datos.mejor() ?: ultimo).let { acabar(it, if (it.isEmpty()) Fallo.NADA else null) }
            override fun onError(codigo: Int) = acabar(ultimo, fallo(codigo))

            // Va más o menos de -2 a 10 decibelios.
            override fun onRmsChanged(nivel: Float) = oyente.nivel(((nivel + 2) / 12).coerceIn(0f, 1f))
            override fun onReadyForSpeech(datos: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onBufferReceived(datos: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(tipo: Int, datos: Bundle?) = Unit
        })
        nuevo.startListening(intento(pistas).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, !conInternet))
    }

    override fun terminar() {
        motor?.stopListening()
    }

    override fun soltar() {
        motor?.destroy()
        motor = null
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
