package com.mesamagic.contador

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import com.mesamagic.contador.arbitro.ClaudeAndroid
import com.mesamagic.contador.arbitro.Salida
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lo que se le pide a Android, sin abrir nada de verdad. */
class ClaudeTest {
    private val pedidos = mutableListOf<Intent>()

    private fun preguntar(hay: (Intent) -> Boolean): Salida {
        val app: Context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
            override fun startActivity(que: Intent) {
                pedidos += que
                if (!hay(que)) throw ActivityNotFoundException()
            }
        }
        return ClaudeAndroid(app).preguntar("¿muere?")
    }

    @Test fun conLaAppSeLePasaElTexto() {
        assertEquals(Salida.APP, preguntar { true })
        pedidos.single().run {
            assertEquals("com.anthropic.claude" to Intent.ACTION_SEND, `package` to action)
            assertEquals("¿muere?", getStringExtra(Intent.EXTRA_TEXT))
            assertTrue("desde fuera de una pantalla hace falta", flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        }
    }

    @Test fun sinLaAppSeAbreLaWebYSinNavegadorSeDice() {
        assertEquals(Salida.WEB, preguntar { it.action == Intent.ACTION_VIEW })
        assertEquals("https://claude.ai/new", pedidos.last().dataString)
        assertEquals(Salida.NADA, preguntar { false })
    }
}
