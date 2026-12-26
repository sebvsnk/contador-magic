package com.mesamagic.contador

import android.Manifest
import android.app.Instrumentation
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource

/** Con la app de verdad y el teclado del sistema. */
class TecladoTest {
    private val sistema: Instrumentation = InstrumentationRegistry.getInstrumentation()

    @get:Rule(order = 0) val limpia = object : ExternalResource() {
        override fun before() {
            sistema.targetContext.filesDir.listFiles()?.forEach { it.deleteRecursively() }
            // El emulador tiene teclado físico; sin esto no enseña el de pantalla.
            sistema.uiAutomation.executeShellCommand("settings put secure show_ime_with_hard_keyboard 1").close()
        }
    }

    @get:Rule(order = 1) val app = createAndroidComposeRule<MainActivity>()

    @Before fun pasarLaPortada() = app.onNodeWithText("Empezar").performTouchInput { click() }.let {}

    private fun teclado(): Int = ViewCompat.getRootWindowInsets(app.activity.window.decorView)!!
        .getInsets(WindowInsetsCompat.Type.ime()).bottom

    @Test fun elArbitroSeEscribeConElTecladoAbierto() {
        sistema.uiAutomation.grantRuntimePermission(sistema.targetContext.packageName, Manifest.permission.RECORD_AUDIO)
        app.onNodeWithText("Empezar con 4 jugadores").performTouchInput { click() }
        app.onNodeWithContentDescription("Preguntar al árbitro").performTouchInput { click() }
        app.onNodeWithText("Ahora no").performTouchInput { click() }
        // Según lo que tenga el emulador, escucha o pregunta cómo dictar.
        app.waitUntil("No se puede escribir", 8000) { app.onAllNodesWithText("Escribir").fetchSemanticsNodes().size == 1 }
        app.onNodeWithText("Escribir").performTouchInput { click() }
        app.waitUntil("No sale el teclado", 8000) { teclado() > 200 }
        for (que in listOf(app.onNodeWithContentDescription("Pregunta para el árbitro"), app.onNodeWithText("Preguntar"))) {
            val pie = que.fetchSemanticsNode().boundsInRoot.bottom
            val libre = app.activity.window.decorView.height - teclado()
            assertTrue("acaba en $pie y el teclado empieza en $libre", pie <= libre)
        }
    }

    @Test fun elCampoDeAbajoSeVeConElTeclado() {
        for (que in listOf("Nombre de Jugador 1", "Comandante de Jugador 2")) {
            val campo = app.onNodeWithContentDescription(que)
            campo.performTouchInput { click() }
            app.waitUntil("$que: no sale el teclado", 8000) { teclado() > 200 }
            // Android da la altura final desde el principio, pero la pantalla sube a la vez que el teclado.
            val libre = { app.activity.window.decorView.height - teclado() }
            val pie = { campo.fetchSemanticsNode().boundsInRoot.bottom }
            runCatching { app.waitUntil(5000) { pie() <= libre() } }
            assertTrue("$que acaba en ${pie()} y el teclado empieza en ${libre()}", pie() <= libre())
        }
        app.runOnUiThread {
            WindowCompat.getInsetsController(app.activity.window, app.activity.window.decorView)
                .hide(WindowInsetsCompat.Type.ime())
        }
        app.waitUntil("El teclado no se cierra", 8000) { teclado() == 0 }
    }
}
