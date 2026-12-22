# Contador completo: plan de construcción

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Una app Android instalable en la Galaxy Tab S10 FE con la que se juega una partida entera de Magic de 2 a 6 jugadores, sin internet.

**Architecture:** La partida es una lista de cambios que solo crece; el estado, el historial y los avisos se calculan a partir de ella en Kotlin puro. Un único `ViewModel` recibe las acciones, guarda en disco tras cada una y alimenta tres pantallas en Compose. El dibujo se copia de la maqueta: mismas medidas, mismos trazados.

**Tech Stack:** Kotlin 2.4.21, Jetpack Compose (BOM 2026.09.00), kotlinx.serialization 1.13.0, AGP 9.5.3, Gradle 9.6.0, JUnit 4.13.2.

**Spec:** `docs/superpowers/specs/2026-12-22-contador-vidas-magic-design.md`. Referencia visual: `docs/maqueta/Main.dc.html`.

**Alcance:** paso 1 del apartado 9 de la especificación. El árbitro tiene su propia prueba corta y su propio plan. Hasta entonces el micrófono muestra «El árbitro llegará en la próxima versión», y no aparece el botón «Ajustes», porque todo lo que contiene es del árbitro.

## Global Constraints

- `minSdk 33`, `compileSdk 37`, **`targetSdk 35`**. Con 36 o más, Android ignora el bloqueo en horizontal en tablets.
- Orientación `landscape` fija, no `sensorLandscape`: la tablet está plana y el sensor la giraría sola. Barras del sistema ocultas y pantalla siempre encendida.
- Sin permisos en el manifiesto. `allowBackup="false"`.
- Paquete `com.mesamagic.contador`, nombre visible «Mesa Magic». Un solo módulo, `app`.
- El paquete `juego` no importa nada de `android.*` ni `androidx.*`.
- Todo texto visible en español, copiado literalmente de la especificación o la maqueta.
- Una unidad de maqueta es 1 dp dentro de la app: se sustituye `LocalDensity` por `Density(anchoPx / 1280f, fontScale = 1f)`. El lienzo es de 1280 × 800, centrado.
- Ventanas `Dialog` y `Popup` prohibidas: vuelven a sacar las barras del sistema. Todo aviso se dibuja en el mismo árbol.
- Colores, trazados y tiempos se copian de `docs/maqueta/Main.dc.html` por el nombre de su constante (`COL`, `ICO`, `FORMA`, `LUNA`, `CORTE`, `TONO`, `GRIETA`, `ASTILLA`, `ESQ`).
- Tipografías dentro de la app, con `fontFeatureSettings = "lnum"`.
- Java para Gradle: `C:/Program Files/Android/Android Studio/jbr`.

## Review Focus

1. **Archivo de partida dañado** (batería agotada a mitad de escribir): la app abre igualmente y conserva el archivo dañado aparte. → Tarea 5
2. **Los dos últimos jugadores caen**: «Nadie queda en pie», sin ganador falso y sin turnos infinitos. → Tarea 3
3. **Toque junto al borde inclinado** entre dos paneles: cuenta para el panel que se ve bajo el dedo, no para el del rectángulo que lo contiene. → Tarea 8
4. **Nombre de 16 letras anchas y vidas de cuatro caracteres** (−100) en el panel estrecho: nada se sale ni tapa los botones. → Tarea 9
5. **Teclado abierto** al escribir en un panel de abajo: el campo sigue a la vista. → Tarea 10

## Decisiones de este plan

- La confirmación de partida nueva sale al pulsar «Empezar», no al abrir la pantalla: abrirla no destruye nada.
- «Recuperar la anterior» aparece en «Nueva partida» si hay una guardada. Intercambia las dos.
- Las preguntas de cada jugador salen **dentro de su panel**, giradas hacia él.
- El primer arranque abre «Nueva partida». Los siguientes, la mesa. Los nombres se conservan de una partida a otra.

## Archivos

Raíz del proyecto y del repositorio: `F:/Magic/APP ANDROID`. Código en `app/src/main/java/com/mesamagic/contador/`.

| Archivo | Responsabilidad |
| --- | --- |
| `juego/Formato.kt` | Formatos, contadores y vidas iniciales |
| `juego/Partida.kt` | Tipos guardados: `Partida`, `Config`, `Cambio` |
| `juego/Acciones.kt` | Lo que se le puede hacer a una partida |
| `juego/Estado.kt` | Cálculo del estado |
| `juego/Historial.kt` | Líneas del historial, textos y aviso «+5» |
| `guardado/Almacen.kt` | Leer y escribir en disco |
| `MesaViewModel.kt` | Acciones, pantalla actual y guardado |
| `MainActivity.kt` | Ventana, lienzo y elección de pantalla |
| `dibujo/Tema.kt` | Colores, `mezcla`, `tono` y tipografías |
| `dibujo/Sitio.kt` | Geometría de los paneles |
| `dibujo/Vidrio.kt` | Vidrieras, grietas y rosetón |
| `dibujo/Iconos.kt` | Iconos |
| `mesa/Mesa.kt` | Pantalla de mesa y barra central |
| `mesa/Panel.kt` | Un panel: vidrio, número y mitades táctiles |
| `mesa/Fichas.kt` | Contadores, tira de edición y menús del panel |
| `mesa/Nueva.kt` | Nueva partida |
| `mesa/Registro.kt` | Historial y daño de comandante |

Pruebas sin tablet en `app/src/test/…`, con tablet en `app/src/androidTest/…`, con los mismos paquetes.

Órdenes, siempre desde la raíz y con `JAVA_HOME` puesto:

- Rápidas: `./gradlew testDebugUnitTest --tests "<clase>"`
- Con emulador: `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<clase>`

---

### Task 1: Proyecto que arranca en el emulador de tablet

**Files:**
- Create: `.gitignore`, `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradlew`, `gradlew.bat`, `gradle/wrapper/*`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `MainActivity.kt`
- Create fuera del repositorio: `~/.android/avd/Tab_S10_FE.ini` y `Tab_S10_FE.avd/config.ini`
- Test: `androidTest/…/ArranqueTest.kt`

**Interfaces:**
- Produces: `@Composable fun Lienzo(contenido: @Composable BoxScope.() -> Unit)`, que pone la densidad de maqueta y centra la caja de 1280 × 800.

- [ ] **Step 1:** `git init -b main` en `F:/Magic/APP ANDROID`. `.gitignore`: `.gradle/`, `build/`, `local.properties`, `.idea/`, `.kotlin/`, `*.apk`, `*.keystore`. Commit de `docs/` con «docs: especificación, maqueta y plan».
- [ ] **Step 2:** Descargar `https://services.gradle.org/distributions/gradle-9.6.0-bin.zip` a la carpeta temporal de la sesión, comprobar que su SHA-256 es `bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01` (141 MB) y generar el wrapper con `gradle wrapper --gradle-version 9.6.0`. Poner `distributionSha256Sum` en `gradle-wrapper.properties`.
- [ ] **Step 3:** Archivos de Gradle. Plugins: `com.android.application`, `org.jetbrains.kotlin.plugin.compose` y `org.jetbrains.kotlin.plugin.serialization`. **No** aplicar `org.jetbrains.kotlin.android`: AGP 9 ya lo incluye. Dependencias: `activity-compose` 1.13.1, `lifecycle-viewmodel-compose` y `lifecycle-runtime-compose` 2.11.1, `compose-bom` con `ui`, `foundation` y `animation` (sin `material3`), `kotlinx-serialization-json`; en pruebas `junit`, `kotlinx-coroutines-test` 1.11.0, `ui-test-junit4`, `ui-test-manifest`, `androidx.test.ext:junit` 1.3.0 y `androidx.test:runner` 1.7.0. Si Kotlin 2.4.21 no compila con AGP 9.5.3, usar 2.5.0 y anotarlo aquí.
- [ ] **Step 4:** Emulador: copiar los campos de `Medium_Phone.avd/config.ini` con `AvdId=Tab_S10_FE`, `hw.lcd.width=2304`, `hw.lcd.height=1440`, `hw.lcd.density=240`, `hw.initialOrientation=landscape`, `hw.ramSize=4096`, sin `skin.*` y con `showDeviceFrame=no`. Arrancar con `emulator -avd Tab_S10_FE` en segundo plano y esperar a `adb shell getprop sys.boot_completed` = `1`.
- [ ] **Step 5: Prueba que falla**

```kotlin
class ArranqueTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()
    @Test fun abreEnHorizontalYLlenaLaPantalla() {
        assertEquals(Configuration.ORIENTATION_LANDSCAPE, app.activity.resources.configuration.orientation)
        val r = app.onNodeWithTag("lienzo").fetchSemanticsNode().size
        assertEquals(2304, r.width); assertEquals(1440, r.height)
    }
    @Test fun mantieneLaPantallaEncendida() =
        assertTrue(app.activity.window.attributes.flags and FLAG_KEEP_SCREEN_ON != 0)
}
```

- [ ] **Step 6:** `./gradlew connectedDebugAndroidTest …ArranqueTest` → falla.
- [ ] **Step 7:** `MainActivity` con barras ocultas (`BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`), pantalla encendida y `Lienzo` con fondo `#0E1013`.
- [ ] **Step 8:** Repetir → 2 pruebas correctas.
- [ ] **Step 9:** Commit «feat: proyecto Android que arranca en horizontal».

### Task 2: Contar vidas y contadores

**Files:**
- Create: `juego/Formato.kt`, `juego/Partida.kt`, `juego/Acciones.kt`, `juego/Estado.kt`
- Test: `test/…/juego/ContarTest.kt`, `test/…/juego/Ayuda.kt`

**Interfaces:**
- Produces:

```kotlin
enum class Contador { VIDA, COMANDANTE, VENENO, RADIACION, IMPUESTO }
enum class Formato(val titulo: String, val vidas: Int, val contadores: List<Contador>) // COMMANDER, BRAWL, ESTANDAR, MODERN, PAUPER, LIBRE
fun Formato.vidasIniciales(jugadores: Int): Int
@Serializable data class Jugador(val nombre: String = "", val comandante: String = "")
@Serializable data class Config(val formato: Formato, val vidas: Int, val jugadores: List<Jugador>, val empieza: Int)
fun Config.nombre(i: Int): String                      // «Jugador 1» si está en blanco
@Serializable sealed interface Cambio { val id: Int; val hora: Long }
@Serializable data class Ajuste(override val id: Int, override val hora: Long, val jugador: Int, val contador: Contador, val cantidad: Int, val origen: Int? = null) : Cambio
@Serializable data class Partida(val config: Config, val cambios: List<Cambio> = emptyList())
const val AGRUPAR_MS = 2500L
fun Partida.ajustar(jugador: Int, contador: Contador, cantidad: Int, hora: Long, origen: Int? = null): Partida
data class EstadoJugador(val vida: Int, val veneno: Int, val radiacion: Int, val lanzamientos: Int, val dano: List<Int>, val grieta: Int /* Task 3 añade marca y causa */)
data class Estado(val jugadores: List<EstadoJugador> /* Task 3 añade turno, ronda y muele */)
fun Partida.estado(): Estado
```

`contadores` no incluye `VIDA`, que existe siempre, y sigue el orden de la maqueta: comandante, veneno, radiación, impuesto. `hora` es la del **último** toque del grupo.

- [ ] **Step 1: Pruebas que fallan.** `Ayuda.kt`: `fun mesa(n: Int = 4, f: Formato = COMMANDER, empieza: Int = 0) = Partida(Config(f, f.vidasIniciales(n), List(n) { Jugador() }, empieza))`.

```kotlin
class ContarTest {
    @Test fun vidasPorFormato() {
        assertEquals(listOf(40, 30, 20, 20, 20, 30), Formato.entries.map { it.vidasIniciales(4) })
        assertEquals(25, BRAWL.vidasIniciales(2))
    }
    @Test fun contadoresPorFormato() {
        assertEquals(listOf(COMANDANTE, VENENO, RADIACION, IMPUESTO), COMMANDER.contadores)
        assertEquals(listOf(VENENO, IMPUESTO), BRAWL.contadores)
        assertEquals(listOf(VENENO), PAUPER.contadores)
    }
    @Test fun toquesSeguidosSonUnCambio() {
        val p = mesa().ajustar(0, VIDA, -1, 1000).ajustar(0, VIDA, -1, 3499)
        assertEquals(1, p.cambios.size); assertEquals(38, p.estado().jugadores[0].vida)
    }
    @Test fun aLosDosSegundosYMedioEsOtroCambio() =
        assertEquals(2, mesa().ajustar(0, VIDA, -1, 1000).ajustar(0, VIDA, -1, 3500).cambios.size)
    @Test fun otroJugadorNoSeparaYElGrupoPasaAlFinal() {
        val p = mesa().ajustar(0, VIDA, -1, 1000).ajustar(1, VIDA, -1, 1500).ajustar(0, VIDA, -1, 2000)
        assertEquals(listOf(1 to -1, 0 to -2), p.cambios.map { (it as Ajuste).jugador to it.cantidad })
    }
    @Test fun sumarYRestarSeguidoNoDejaCambio() =
        assertTrue(mesa().ajustar(0, VIDA, 1, 1000).ajustar(0, VIDA, -1, 1200).cambios.isEmpty())
    @Test fun unRelojQueRetrocedeNoAgrupa() =
        assertEquals(2, mesa().ajustar(0, VIDA, -1, 5000).ajustar(0, VIDA, -1, 1000).cambios.size)
    @Test fun lasVidasBajanDeCeroYElVenenoNo() {
        assertEquals(-5, mesa().ajustar(0, VIDA, -45, 0).estado().jugadores[0].vida)
        assertEquals(mesa(), mesa().ajustar(0, VENENO, -1, 0))
    }
    @Test fun elDanoDeComandanteRestaVidasYAlCorregirLasDevuelve() {
        val p = mesa().ajustar(1, COMANDANTE, 6, 0, origen = 3)
        assertEquals(34, p.estado().jugadores[1].vida); assertEquals(6, p.estado().jugadores[1].dano[3])
        assertEquals(36, p.ajustar(1, COMANDANTE, -2, 9000, origen = 3).estado().jugadores[1].vida)
    }
    @Test fun comandantesDistintosNoSeAgrupan() =
        assertEquals(2, mesa().ajustar(0, COMANDANTE, 1, 0, 1).ajustar(0, COMANDANTE, 1, 100, 2).cambios.size)
    @Test fun unContadorQueElFormatoNoTieneSeIgnora() =
        assertEquals(mesa(f = BRAWL), mesa(f = BRAWL).ajustar(0, COMANDANTE, 5, 0, 1))
    @Test fun grietas() = assertEquals(listOf(0, 1, 1, 2, 2),
        listOf(-27, -28, -33, -34, -40).map { mesa().ajustar(0, VIDA, it, 0).estado().jugadores[0].grieta })
}
```

- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests "*ContarTest"` → no compila.
- [ ] **Step 3:** Implementar. Al agrupar, el cambio conserva su `id` y **pasa al final de la lista**, para que «el último cambio» sea siempre el último tocado. Solo se agrupa con cambios posteriores al último que no sea `Ajuste`. `grieta`: 2 con `vida <= inicial × 0,15`, 1 con `<= 0,30`.
- [ ] **Step 4:** Repetir → 12 pruebas correctas.
- [ ] **Step 5:** Commit «feat: contar vidas y contadores».

### Task 3: Turnos, eliminación, radiación y deshacer

**Files:**
- Modify: `juego/Partida.kt`, `juego/Acciones.kt`, `juego/Estado.kt`
- Test: `test/…/juego/TurnosTest.kt`, `test/…/juego/DeshacerTest.kt`

**Interfaces:**
- Consumes: todo lo de la tarea 2.
- Produces:

```kotlin
enum class Marca { SIGUE, SALE }
enum class Causa { SIN_VIDAS, VENENO, COMANDANTE, SALE }
@Serializable data class Turno(override val id: Int, override val hora: Long, val jugador: Int) : Cambio
@Serializable data class Molida(override val id: Int, override val hora: Long, val jugador: Int, val molidas: Int, val noTierras: Int) : Cambio
@Serializable data class Marcado(override val id: Int, override val hora: Long, val jugador: Int, val marca: Marca?) : Cambio // null = vuelve a contar
@Serializable data class Deshacer(override val id: Int, override val hora: Long, val anula: Int) : Cambio
fun Partida.pasarTurno(hora: Long): Partida
fun Partida.moler(noTierras: Int, hora: Long): Partida       // del jugador con el turno
fun Partida.marcar(jugador: Int, marca: Marca?, hora: Long): Partida
fun Partida.deshacer(hora: Long): Partida
fun Partida.anulados(): Set<Int>
// EstadoJugador gana: marca: Marca?, causa: Causa?
// Estado gana: turno: Int, ronda: Int, muele: Int, y las propiedades terminada: Boolean, ganador: Int?
```

- [ ] **Step 1: Pruebas que fallan**

```kotlin
class TurnosTest {
    private fun Partida.vez(veces: Int) = (1..veces).fold(this) { p, _ -> p.pasarTurno(0) }
    private fun Partida.tr() = estado().run { turno to ronda }
    @Test fun laRondaSubeAlVolverAQuienEmpezo() {
        val p = mesa(empieza = 2)
        assertEquals(listOf(2 to 1, 3 to 1, 0 to 1, 1 to 1, 2 to 2), (0..4).map { p.vez(it).tr() })
    }
    @Test fun laRondaSubeAunqueQuienEmpezoEsteEliminado() {
        val p = mesa(3).ajustar(0, VIDA, -40, 0)
        assertEquals(listOf(1 to 1, 2 to 1, 1 to 2), (1..3).map { p.vez(it).tr() })
    }
    @Test fun causas() {
        fun causa(p: Partida) = p.estado().jugadores[0].causa
        assertEquals(Causa.SIN_VIDAS, causa(mesa().ajustar(0, VIDA, -40, 0)))
        assertNull(causa(mesa().ajustar(0, VENENO, 9, 0)))
        assertEquals(Causa.VENENO, causa(mesa().ajustar(0, VENENO, 10, 0)))
        assertNull(causa(mesa().ajustar(0, COMANDANTE, 11, 0, 1).ajustar(0, COMANDANTE, 10, 0, 2)))
        assertEquals(Causa.COMANDANTE, causa(mesa().ajustar(0, COMANDANTE, 21, 0, 1)))
    }
    @Test fun sigueEnJuegoYVuelveAContar() {
        val p = mesa().ajustar(0, VIDA, -40, 0).marcar(0, Marca.SIGUE, 1)
        assertNull(p.estado().jugadores[0].causa)
        assertEquals(Causa.SIN_VIDAS, p.marcar(0, null, 2).estado().jugadores[0].causa)
    }
    @Test fun saleDeLaPartida() = assertEquals(Causa.SALE, mesa().marcar(0, Marca.SALE, 0).estado().jugadores[0].causa)
    @Test fun ganaElUltimo() {
        val e = mesa(2).ajustar(0, VIDA, -40, 0).estado()
        assertTrue(e.terminada); assertEquals(1, e.ganador)
    }
    @Test fun siCaenTodosNoGanaNadieYNoHayMasTurnos() {
        val p = mesa(2).ajustar(0, VIDA, -40, 0).ajustar(1, VIDA, -40, 0)
        assertTrue(p.estado().terminada); assertNull(p.estado().ganador); assertEquals(p, p.pasarTurno(9))
    }
    @Test fun radiacionAvisaUnaVezPorTurno() {
        val p = mesa().ajustar(1, RADIACION, 3, 0).pasarTurno(1)
        assertEquals(3, p.estado().muele)
        val q = p.moler(2, 2); val j = q.estado().jugadores[1]
        assertEquals(p.cambios.size + 1, q.cambios.size)
        assertEquals(listOf(38, 1, 0), listOf(j.vida, j.radiacion, q.estado().muele))
        assertEquals(0, p.moler(0, 2).estado().muele)
        assertEquals(3, q.deshacer(3).estado().muele)
    }
    @Test fun laRadiacionGanadaEnElPropioTurnoNoAvisa() =
        assertEquals(0, mesa().ajustar(0, RADIACION, 2, 0).estado().muele)
    @Test fun noSeMuelenMasDeLasQueHay() {
        assertThrows(IllegalArgumentException::class.java) { mesa().ajustar(1, RADIACION, 1, 0).pasarTurno(1).moler(2, 2) }
    }
}
class DeshacerTest {
    @Test fun anulaElUltimoSinBorrarlo() {
        val p = mesa().ajustar(0, VIDA, -3, 0).ajustar(1, VIDA, -1, 0).deshacer(5)
        assertEquals(listOf(37, 40), p.estado().jugadores.take(2).map { it.vida }); assertEquals(3, p.cambios.size)
    }
    @Test fun deshaceTurnosYSeRepiteHastaElPrincipio() {
        val p = mesa(2).pasarTurno(0).pasarTurno(0).ajustar(0, VIDA, -1, 0)
        assertEquals(1, p.deshacer(1).deshacer(1).estado().ronda)
        val q = (1..3).fold(p) { x, _ -> x.deshacer(1) }
        assertEquals(mesa(2).estado(), q.estado()); assertEquals(q, q.deshacer(2))
    }
    @Test fun trasDeshacerNoSeAgrupaConLoAnulado() {
        val p = mesa().ajustar(0, VIDA, -1, 0).deshacer(10).ajustar(0, VIDA, -1, 20)
        assertEquals(3, p.cambios.size); assertEquals(39, p.estado().jugadores[0].vida)
    }
}
```

- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests "*TurnosTest" --tests "*DeshacerTest"` → no compila.
- [ ] **Step 3:** Implementar. `muele` es la radiación **actual** del jugador con el turno, pero solo si ya tenía alguna cuando le llegó, no está eliminado y no hay una `Molida` suya sin anular desde ese `Turno`. `SALE` elimina siempre; `SIGUE` evita cualquier otra causa. La causa se decide en el orden vidas, veneno, comandante. `deshacer` anula el último cambio sin anular que no sea `Deshacer`; si no hay, devuelve la misma partida.
- [ ] **Step 4:** Repetir, junto con `*ContarTest` → 25 pruebas correctas.
- [ ] **Step 5:** Commit «feat: turnos, eliminación, radiación y deshacer».

### Task 4: Historial y aviso de cambio

**Files:**
- Create: `juego/Historial.kt`
- Test: `test/…/juego/HistorialTest.kt`

**Interfaces:**
- Produces:

```kotlin
data class Linea(val cambio: Cambio, val texto: String, val antes: String?, val despues: String?, val anulada: Boolean)
data class GrupoTurno(val ronda: Int, val jugador: Int, val anulado: Boolean, val lineas: List<Linea>)
fun Partida.historial(): List<GrupoTurno>               // lo más nuevo primero, en grupos y en líneas
fun Partida.aviso(jugador: Int, ahora: Long): Int?      // efecto en vidas del grupo aún abierto
```

- [ ] **Step 1: Pruebas que fallan**

```kotlin
class HistorialTest {
    private fun Partida.ultima() = historial().first().lineas.first()
    private fun texto(p: Partida) = p.ultima().run { listOf(texto, antes, despues) }
    @Test fun textos() {
        assertEquals(listOf("Jugador 1 gana 2 vidas", "40", "42"), texto(mesa().ajustar(0, VIDA, 2, 0)))
        assertEquals("Jugador 1 pierde 1 vida", mesa().ajustar(0, VIDA, -1, 0).ultima().texto)
        assertEquals(listOf("Jugador 2 recibe 6 del comandante de Jugador 4", "40", "34"), texto(mesa().ajustar(1, COMANDANTE, 6, 0, 3)))
        val c = mesa().ajustar(1, COMANDANTE, 6, 0, 3)
        assertEquals("Corrección: 2 menos de daño de comandante a Jugador 2", c.ajustar(1, COMANDANTE, -2, 9000, 3).ultima().texto)
        assertEquals(listOf("Jugador 1 recibe 2 de veneno", "0", "2"), texto(mesa().ajustar(0, VENENO, 2, 0)))
        assertEquals("Jugador 1 recibe 2 de radiación", mesa().ajustar(0, RADIACION, 2, 0).ultima().texto)
        assertEquals(listOf("Jugador 1 vuelve a lanzar su comandante", "+0", "+2"), texto(mesa().ajustar(0, IMPUESTO, 1, 0)))
        assertEquals("Jugador 1 sale de la partida", mesa().marcar(0, Marca.SALE, 0).ultima().texto)
        assertEquals("Jugador 1 sigue en juego", mesa().marcar(0, Marca.SIGUE, 0).ultima().texto)
    }
    @Test fun textoDeLaMolida() {
        val p = mesa().ajustar(1, RADIACION, 3, 0).pasarTurno(1)
        assertEquals("Jugador 2 muele 3 por radiación y pierde 2 vidas", p.moler(2, 2).ultima().texto)
        assertEquals("Jugador 2 muele 3 por radiación y no pierde vidas", p.moler(0, 2).ultima().texto)
    }
    @Test fun cadaTurnoEncabezaSusCambiosYLoNuevoVaArriba() {
        val p = mesa().ajustar(0, VIDA, -1, 0).pasarTurno(1).ajustar(1, VIDA, -2, 2).ajustar(2, VIDA, -3, 3)
        val h = p.historial()
        assertEquals(listOf(1, 0), h.map { it.jugador })
        assertEquals(listOf("Jugador 3 pierde 3 vidas", "Jugador 2 pierde 2 vidas"), h[0].lineas.map { it.texto })
    }
    @Test fun loDeshechoQuedaTachadoConSusValores() {
        val p = mesa().ajustar(0, VIDA, -1, 0).ajustar(0, VENENO, 1, 0).deshacer(9).deshacer(9)
        assertEquals(listOf(true, true), p.historial().single().lineas.map { it.anulada })
        assertEquals("40" to "39", p.historial().single().lineas.last().run { antes to despues })
    }
    @Test fun unTurnoDeshechoSeMarcaYSeVuelveAlAnterior() {
        val h = mesa().pasarTurno(0).deshacer(1).ajustar(0, VIDA, -1, 2).historial()
        assertEquals(listOf(0 to false, 1 to true), h.map { it.jugador to it.anulado })
    }
    @Test fun aviso() {
        val p = mesa().ajustar(0, VIDA, 5, 1000).ajustar(1, COMANDANTE, 7, 1000, 0)
        assertEquals(listOf(5, -7, null), listOf(p.aviso(0, 3499), p.aviso(1, 1000), p.aviso(0, 3500)))
        assertNull(p.deshacer(1100).aviso(1, 1200))
    }
}
```

- [ ] **Step 2:** `--tests "*HistorialTest"` → no compila.
- [ ] **Step 3:** Implementar. Resto de textos: «pierde N de veneno», «quita N de radiación», «lanza su comandante N veces más» si son varias, «Corrección del impuesto de X» y «X vuelve a contar». Se abre un grupo cada vez que cambia el par ronda-turno; el primero sin líneas no se muestra. Los valores de antes y después son los del momento, aunque el cambio se deshiciera luego. `Deshacer` no tiene línea propia.
- [ ] **Step 4:** Repetir → 6 pruebas correctas.
- [ ] **Step 5:** Commit «feat: historial por turnos».

### Task 5: Guardar en la tablet

**Files:**
- Create: `guardado/Almacen.kt`
- Test: `test/…/guardado/AlmacenTest.kt`

**Interfaces:**
- Produces: `class Almacen(private val carpeta: File) { fun leer(): Partida?; fun guardar(p: Partida); fun archivar(); fun hayAnterior(): Boolean; fun recuperarAnterior(): Partida? }`. Archivos `partida.json`, `anterior.json` y `partida-rota.json`, con la forma `{"version":1,"partida":{…}}`.

- [ ] **Step 1: Pruebas que fallan** (con `TemporaryFolder`)
  - `loGuardadoSeLeeIgual`: una partida con los cinco tipos de `Cambio` se guarda y `leer()` devuelve una igual.
  - `sinArchivoDevuelveNull`.
  - `unArchivoDanadoNoRompeYSeConserva`: con `partida.json` = `{"version":1,"par`, `leer()` es `null`, existe `partida-rota.json` con ese contenido y no queda `partida.json`.
  - `unTemporalAMediasNoAfecta`: con una partida guardada y un `partida.json.tmp` con basura, `leer()` devuelve la buena.
  - `archivarYRecuperarIntercambian`: guardar A, `archivar()`, guardar B, `recuperarAnterior()` devuelve A, `leer()` es A y una segunda llamada devuelve B.
- [ ] **Step 2:** `--tests "*AlmacenTest"` → no compila.
- [ ] **Step 3:** Implementar: escribir en `.tmp`, `fd.sync()` y `Files.move` con `ATOMIC_MOVE` y `REPLACE_EXISTING`. `@SerialName` corto y fijo en cada tipo de `Cambio` (`ajuste`, `turno`, `molida`, `marca`, `deshacer`), para que cambiar el nombre de una clase no invalide partidas guardadas.
- [ ] **Step 4:** Repetir → 5 pruebas correctas.
- [ ] **Step 5:** Commit «feat: guardar y recuperar la partida».

### Task 6: ViewModel

**Files:**
- Create: `MesaViewModel.kt`
- Test: `test/…/MesaViewModelTest.kt`

**Interfaces:**
- Produces:

```kotlin
enum class Pantalla { MESA, NUEVA, HISTORIAL }
data class Borrador(val formato: Formato = COMMANDER, val vidas: Int = 40, val n: Int = 4, val jugadores: List<Jugador> = List(6) { Jugador() }, val empieza: Int? = null)
data class Ui(val partida: Partida?, val pantalla: Pantalla, val borrador: Borrador, val hayAnterior: Boolean, val confirmar: Boolean = false)
class MesaViewModel(almacen: Almacen, private val reloj: () -> Long, private val azar: Random, disco: CoroutineDispatcher) : ViewModel() {
    val ui: StateFlow<Ui>
    fun tocar(jugador: Int, contador: Contador, cantidad: Int, origen: Int? = null)
    fun pasarTurno(); fun moler(noTierras: Int); fun marcar(jugador: Int, marca: Marca?); fun deshacer()
    fun ir(pantalla: Pantalla); fun editar(borrador: Borrador)
    fun empezar(); fun confirmarEmpezar(); fun cancelarEmpezar(); fun recuperarAnterior()
}
```

- [ ] **Step 1: Pruebas que fallan** (con `StandardTestDispatcher` y un reloj manual)
  - `sinPartidaAbreNueva` y `conPartidaGuardadaAbreLaMesa`.
  - `seisJugadoresTocandoALaVezNoPierdenToques`: 600 llamadas `tocar(i % 6, VIDA, -1)` avanzando el reloj 5 ms; las seis vidas quedan en −60 y `almacen.leer()` es igual a `ui.value.partida`.
  - `cambiarFormatoOJugadoresPoneSusVidas`: Brawl con 2 → 25; subir a 3 → 30.
  - `empezarSorteaSiNadieEstaMarcado`: con `Random(1)`, 200 partidas de 3 dan los tres sitios y ningún otro; con `empieza = 2`, siempre 2.
  - `empezarConUnaEnCursoPideConfirmar`: `confirmar` es `true` y la partida no cambia; tras `confirmarEmpezar()` hay partida nueva y `hayAnterior` es `true`. Sin cambios o ya terminada, no pregunta.
  - `losNombresPasanALaSiguiente`.
- [ ] **Step 2:** `--tests "*MesaViewModelTest"` → no compila.
- [ ] **Step 3:** Implementar. Las acciones cambian el estado en el hilo principal. El guardado va por un `Channel` `CONFLATED` leído en `disco`, que en la app es `Dispatchers.IO.limitedParallelism(1)`. `MainActivity` lo crea con `filesDir`, `System::currentTimeMillis` y `Random.Default`.
- [ ] **Step 4:** Repetir → 7 pruebas correctas.
- [ ] **Step 5:** Commit «feat: acciones de la mesa con guardado».

### Task 7: Geometría, vidrieras e iconos

**Files:**
- Create: `dibujo/Tema.kt`, `dibujo/Sitio.kt`, `dibujo/Vidrio.kt`, `dibujo/Iconos.kt`, `app/src/main/res/font/*.ttf`, `docs/licencias/OFL.txt`
- Test: `test/…/dibujo/SitioTest.kt`, `test/…/dibujo/VidrioTest.kt`

**Interfaces:**
- Produces:

```kotlin
val COLORES: List<Pair<Long, Long>>                       // fondo y tinta por jugador, de COL
fun mezcla(a: Long, b: Long, t: Double): Long; fun tono(c: Long, t: Double): Long
val Grenze: FontFamily; val Alegreya: FontFamily
data class Sitio(val jugador: Int, val x: Float, val y: Float, val ancho: Float, val abajo: Boolean,
    val arribaIzq: Float, val arribaDer: Float, val abajoDer: Float, val abajoIzq: Float) {
    fun izquierda(y: Float): Float; fun derecha(y: Float): Float
    val medio: Float; val anchoFichas: Float; val xFichas: Float }
const val ALTO_PANEL = 368f
fun sitios(n: Int): List<Sitio>
class Pieza(val trazo: String, val color: Long)
class Vidrio(val facetas: List<Pieza>, val forma: Pieza, val luna: Pieza?, val repisa: Long, val grieta: String, val astilla: String, val esquirlas: List<Pieza>)
fun vidrio(jugador: Int, caido: Boolean, grieta: Int): Vidrio
fun petalos(n: Int, activo: Int): List<Pieza>
enum class Dibujo { COMANDANTE, VENENO, RADIACION, IMPUESTO, VIDA, ROTO }   // de ICO: cmd, ven, rad, tax, vida, rota
@Composable fun Icono(dibujo: Dibujo, lado: Dp, alfa: Float = 1f)
```

- [ ] **Step 1:** Descargar a `res/font/` los TTF que devuelve `https://fonts.googleapis.com/css2?family=Grenze+Gotisch:wght@500;700` y `…family=Alegreya+Sans:wght@500;700;800` pidiendo con `User-Agent: Mozilla/4.0`: `grenze_500`, `grenze_700`, `alegreya_500`, `alegreya_700`, `alegreya_800`. Guardar su licencia OFL.
- [ ] **Step 2: Pruebas que fallan.** Los valores salen de ejecutar la maqueta.

```kotlin
class SitioTest {
    private fun cerca(e: List<Double>, r: List<Float>) = e.zip(r).forEach { (a, b) -> assertEquals(a, b.toDouble(), 0.02) }
    @Test fun seisJugadores() {
        val s = sitios(6)
        cerca(listOf(783.2, 412.0, 0.0, 0.0, 412.0, 783.2), s.map { it.x })
        cerca(listOf(496.8, 456.0, 496.8, 496.8, 456.0, 496.8), s.map { it.ancho })
        assertEquals(listOf(432f, 432f, 432f, 0f, 0f, 0f), s.map { it.y })
        s[1].run { cerca(listOf(92.8, 363.2, 456.0, 0.0, 228.0, 47.0, 362.0), listOf(arribaIzq, arribaDer, abajoDer, abajoIzq, medio, xFichas, anchoFichas)) }
        s[0].run { cerca(listOf(265.8, 111.78, 362.0), listOf(medio, xFichas, anchoFichas)) }
    }
    @Test fun cuatroYDos() {
        sitios(4)[0].run { cerca(listOf(644.0, 636.0, 318.0, 98.0, 440.0), listOf(x, ancho, medio, xFichas, anchoFichas)) }
        sitios(2)[1].run { cerca(listOf(0.0, 1280.0, 640.0, 420.0), listOf(x, ancho, medio, xFichas)); assertFalse(abajo) }
    }
    @Test fun repartoDeFilas() = assertEquals(listOf(1, 2, 2, 3, 3), (2..6).map { n -> sitios(n).count { it.abajo } })
}
class VidrioTest {
    @Test fun coloresDeLaMaqueta() {
        vidrio(0, false, 2).run {
            assertEquals(16, facetas.size); assertEquals("M0 150L-1584 373L-1530 -318Z", facetas[0].trazo)
            assertEquals(listOf(0xFF1B4F7B, 0xFF386F9C, 0xFF1A4C76, 0xFF173F60), listOf(facetas[0].color, facetas[1].color, forma.color, repisa)) }
        assertEquals(0xFF6AAB7C, vidrio(2, false, 0).forma.color); assertEquals(0xFF797380, vidrio(5, false, 0).forma.color)
        vidrio(1, true, 2).run { assertEquals(18, facetas.size); assertEquals(0xFF40434A, facetas[0].color); assertEquals(8, esquirlas.size) }
    }
    @Test fun soloElSextoTieneLuna() = assertEquals(listOf(5), (0..5).filter { vidrio(it, false, 0).luna != null })
    @Test fun elPetaloDelTurnoVaEncendido() = assertEquals(0xFF1D5B8F, petalos(6, 0)[0].color)
}
```

- [ ] **Step 3:** `--tests "*.dibujo.*"` → no compila.
- [ ] **Step 4:** Portar `geo`, `vidrio`, `petalos`, `mix`, `tono` e `ICO` de la maqueta. Los trazados se convierten con `PathParser` una vez y se recuerdan.
- [ ] **Step 5:** Repetir → 6 pruebas correctas.
- [ ] **Step 6:** Commit «feat: geometría, vidrieras e iconos de la maqueta».

### Task 8: La mesa, para contar

**Files:**
- Create: `mesa/Mesa.kt`, `mesa/Panel.kt`
- Modify: `MainActivity.kt`
- Test: `androidTest/…/mesa/TocarTest.kt`, `androidTest/…/mesa/Prueba.kt`

**Interfaces:**
- Consumes: `MesaViewModel`, `sitios`, `vidrio`, `petalos`, `Icono`, `Partida.aviso`.
- Produces: `@Composable fun Mesa(ui: Ui, vm: MesaViewModel)`, `@Composable fun Panel(sitio: Sitio, estado: Estado, nombre: String, comandante: String, aviso: Int?, alTocar: (Int) -> Unit, pie: @Composable BoxScope.() -> Unit)` y `fun Modifier.tocarOMantener(alTocar: () -> Unit, alMantener: () -> Unit)`. En pruebas, `Prueba.kt` da `fun ComposeContentTestRule.mesa(partida: Partida): MesaViewModel` y `fun ComposeContentTestRule.toque(x: Int, y: Int)` en unidades de maqueta.

- [ ] **Step 1: Pruebas que fallan** (6 jugadores, Commander)
  - `tocarSumaYResta`: «Sumar 1 vida a Jugador 1» → 41; «Restar 1 vida a Jugador 1» → 40.
  - `mantenerSumaDiezUnaSolaVez`: pulsar 600 ms y soltar en «Restar 1 vida a Jugador 2» → 30. Pulsar 500 ms → 39.
  - `elBordeInclinadoCuentaParaElPanelQueSeVe`: `toque(820, 632)` → Jugador 2 con 41 y Jugador 1 con 40; `toque(840, 632)` → Jugador 1 con 39.
  - `losDeArribaCuentanDesdeSuSitio`: `toque(120, 180)` → Jugador 4 con 41.
  - `dosDedosEnDosPanelesALaVez`: punteros 0 y 1 abajo antes de soltar ninguno; los dos paneles cambian.
  - `arrastrarFueraNoCuenta`.
- [ ] **Step 2:** `connectedDebugAndroidTest …TocarTest` → no compila.
- [ ] **Step 3:** Implementar según las secciones «section» y barra central de la maqueta. Recorte del panel con `Modifier.clip` de la forma inclinada, para que los toques también se recorten. `tocarOMantener` con `awaitEachGesture` y espera de 550 ms. Tamaño del número según su longitud: 214 hasta 2 caracteres, 150 con 3, 112 con 4 o más. Barra con «Deshacer», «Historial», «{formato}, ronda {n}», «Turno de {nombre}», «Pasar turno» y «Nueva partida». El micrófono muestra durante 3 segundos «El árbitro llegará en la próxima versión» en la barra.
- [ ] **Step 4:** Repetir → 6 pruebas correctas.
- [ ] **Step 5:** Captura con `adb exec-out screencap -p` con 6 jugadores y otra con 2. Compararlas a ojo con la maqueta y corregir diferencias.
- [ ] **Step 6:** Commit «feat: mesa con vidas y turnos».

### Task 9: Contadores, radiación y eliminados

**Files:**
- Create: `mesa/Fichas.kt`
- Modify: `mesa/Mesa.kt`, `mesa/Panel.kt`
- Test: `androidTest/…/mesa/FichasTest.kt`

**Interfaces:**
- Produces: `sealed interface Abierto { data class Contar(val contador: Contador, val origen: Int?); data object Moler; data object Eliminado; data object Nombre }` y `@Composable fun Fichas(sitio: Sitio, partida: Partida, estado: Estado, abierto: Abierto?, abrir: (Abierto?) -> Unit, vm: MesaViewModel)`. Cada jugador puede tener uno abierto y nadie más se lo cierra (corregido tras la revisión final: con uno solo para toda la mesa, los toques siguientes caían en otro contador).

- [ ] **Step 1: Pruebas que fallan**
  - `veneno`: tocar «Veneno de Jugador 1: 0», «Añadir uno» dos veces y «Listo» → existe «Veneno de Jugador 1: 2».
  - `danoDeComandante`: «Daño de comandante de Jugador 2 a Jugador 1: 0» +1 → vidas 39.
  - `impuesto`: +1 → «Impuesto de comandante de Jugador 1: 2».
  - `cadaFormatoEnsenaSusContadores`: en Pauper no hay radiación, impuesto ni daño de comandante.
  - `molerDesdeElAviso`: con 3 de radiación en Jugador 2 y su turno, tocar «Muele 3 por radiación» abre en su panel «¿Cuántas no eran tierra?»; el valor empieza en 0 y no pasa de 3; con 2 y «Listo» → 38 vidas, 1 de radiación, sin aviso.
  - `eliminadoYSigueEnJuego`: con 0 vidas, tocar «Eliminado sin vidas» y «Sigue en juego» → desaparece «Eliminado», se lee «Sigue en juego»; tocarlo y «Vuelve a contar» → vuelve «Eliminado sin vidas».
  - `saleDeLaPartida`: mantener el nombre de Jugador 3 y tocar «Sale de la partida» → «Eliminado porque sale».
  - `finDePartida`: con 2 jugadores, uno a 0 → «Gana Jugador 2». El otro a 0 → «Nadie queda en pie».
  - `nombresLargosYVidasDeCuatroCifras`: 6 jugadores «WWWWWWWWWWWWWWWW», Jugador 2 a −100 y eliminado: su nombre no se cruza con «Eliminado», y el número no se cruza con los círculos − y +.
- [ ] **Step 2:** `connectedDebugAndroidTest …FichasTest` → no compila.
- [ ] **Step 3:** Implementar con las medidas de la maqueta (`wr`, `wc`, alto 74, icono 34). Contador a 0 con icono al 60 %. Descripciones accesibles según la causa: «Eliminado sin vidas», «Eliminado por veneno», «Eliminado por comandante» y «Eliminado porque sale»; a la vista, icono y «Eliminado», con el corazón roto en la primera y la última. La ficha de radiación se enciende en `#F2CB1D` cuando `muele > 0`. Al moler, la tira de − y + ocupa el sitio de las fichas y la pregunta el del nombre. Al terminar la partida, «Nueva partida» pasa a fondo `#E0A526`.
- [ ] **Step 4:** Repetir, junto con `TocarTest` → 15 pruebas correctas.
- [ ] **Step 5:** Captura del estado final de la maqueta (constante `FINAL`) y comparación a ojo.
- [ ] **Step 6:** Commit «feat: contadores, radiación y eliminados».

### Task 10: Nueva partida

**Files:**
- Create: `mesa/Nueva.kt`
- Modify: `MainActivity.kt`
- Test: `androidTest/…/mesa/NuevaTest.kt`

**Interfaces:**
- Produces: `@Composable fun Nueva(ui: Ui, vm: MesaViewModel)`

- [ ] **Step 1: Pruebas que fallan**
  - `empezarBrawlDeDos`: Brawl, 2 jugadores, «Empezar con 2 jugadores» → mesa con 25 y 25.
  - `vidasDeCincoEnCinco`: «Bajar 5 vidas» desde 20 cuatro veces → 5, no 0.
  - `comandanteSoloEnCommanderYBrawl`: en Modern no existe el campo «Comandante de Jugador 1».
  - `marcarQuienEmpieza`: tocar el panel de Jugador 3 fuera de sus campos → se lee «Empieza» en él; volver a tocarlo lo quita. Al empezar, el turno es suyo.
  - `elCampoDeAbajoSeVeConElTeclado`: enfocar «Nombre de Jugador 1» → con el teclado abierto, el borde inferior del campo queda por encima del teclado.
  - `confirmarSiHayUnaEnCurso`: aparece «Hay una partida en curso»; «Seguir con ella» la conserva y «Empezar otra» la cambia.
  - `recuperarLaAnterior`: tras empezar otra, el botón vuelve a poner la primera con sus vidas.
- [ ] **Step 2:** `connectedDebugAndroidTest …NuevaTest` → no compila.
- [ ] **Step 3:** Implementar según el bloque `enNueva` de la maqueta. Los campos empiezan a 35 del borde superior del panel: nombre (máximo 16) y, 8 más abajo, comandante (máximo 32). Con el teclado abierto, el contenido sube lo justo para que se vea el campo enfocado, usando `WindowInsets.ime`. «Volver» solo sale si hay partida. El botón atrás del sistema equivale a «Volver».
- [ ] **Step 4:** Repetir → 7 pruebas correctas.
- [ ] **Step 5:** Captura y comparación a ojo. Commit «feat: nueva partida».

### Task 11: Historial

**Files:**
- Create: `mesa/Registro.kt`
- Modify: `MainActivity.kt`
- Test: `androidTest/…/mesa/RegistroTest.kt`

**Interfaces:**
- Consumes: `Partida.historial()`.
- Produces: `@Composable fun Registro(ui: Ui, vm: MesaViewModel)`

- [ ] **Step 1: Pruebas que fallan**
  - `vacio`: «Aún no hay cambios. Cada vida, veneno o daño que toquéis quedará anotado aquí.»
  - `deshacerTachaYNoBorra`: tras «Deshacer lo último», la línea sigue y su descripción accesible empieza por «Deshecho:».
  - `matrizDeComandante`: con 12 de Jugador 4 a Jugador 2, la celda «Jugador 2 recibe de Jugador 4: 12». En Pauper la matriz no aparece.
  - `girarAlOtroLado`: el contenido gira 180° y los botones siguen funcionando.
  - `quinientosCambios`: con 500 cambios la lista abre y se desplaza hasta el primero.
- [ ] **Step 2:** `connectedDebugAndroidTest …RegistroTest` → no compila.
- [ ] **Step 3:** Implementar con `LazyColumn` según el bloque `enHistorial`. Encabezado «Ronda {n}, turno de {nombre}», y en cada línea la hora `HH:mm` en pequeño. Líneas y encabezados anulados, tachados y al 50 %.
- [ ] **Step 4:** Repetir → 5 pruebas correctas.
- [ ] **Step 5:** Captura y comparación a ojo. Commit «feat: historial y daño de comandante».

### Task 12: Movimiento

**Files:**
- Modify: `mesa/Panel.kt`, `mesa/Mesa.kt`
- Test: `androidTest/…/mesa/MovimientoTest.kt`

**Interfaces:**
- Consumes: `EstadoJugador.vida`, `.grieta`, `.causa`. No produce nada para otras tareas.

- [ ] **Step 1: Pruebas que fallan** (con `mainClock.autoAdvance = false`)
  - `seCuentaDuranteElEstallido`: eliminar a Jugador 2, avanzar 100 ms y sumar 1 a Jugador 1 → 41 en el siguiente fotograma.
  - `nadaSeAnimaAlAbrirUnaPartidaGuardada`: con un jugador ya eliminado al abrir, no hay esquirlas visibles en el primer fotograma.
- [ ] **Step 2:** `connectedDebugAndroidTest …MovimientoTest` → falla.
- [ ] **Step 3:** Implementar con los tiempos y curvas de `componentDidUpdate`: número 340 ms, destello 620, grieta 420, esquirlas 620 con 45 entre cada una, encendido inicial 480 con 110 entre paneles, turno 500. Todo dentro de `graphicsLayer` o del dibujo, sin recomponer en cada fotograma. Compose ya respeta la opción de quitar animaciones.
- [ ] **Step 4:** Repetir, junto con el resto de `androidTest` → todas correctas.
- [ ] **Step 5:** Con `adb shell settings put global animator_duration_scale 0`, comprobar que los cambios son instantáneos y no queda nada a medias. Devolverlo a 1.
- [ ] **Step 6:** Commit «feat: animaciones de la mesa».

### Task 13: Partida completa y APK

**Files:**
- Create: `docs/instalar.md`, `docs/prueba-en-la-tablet.md`, `app/src/main/res/mipmap-*/` (icono: el rosetón de seis colores)
- Modify: `app/build.gradle.kts`
- Test: `androidTest/…/PartidaCompletaTest.kt`

- [ ] **Step 1: Prueba `partidaDeCommanderDeSeis`:** crear la partida con nombres, jugar 3 rondas, usar los cinco contadores, moler, deshacer dos veces y eliminar a cinco. Termina en «Gana …» y el historial tiene todos los cambios. Ejecutar → correcta. Si falla, corregir la causa en su tarea.
- [ ] **Step 2: Cierre a la fuerza:** cambiar tres vidas, `adb shell am force-stop com.mesamagic.contador` un segundo después, reabrir → las tres siguen.
- [ ] **Step 3:** Tipo `release` firmado con la clave de depuración del PC y sin minificar. Las versiones de depuración de Compose van a tirones, así que la tablet se prueba con esta. `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`. Instalarla en el emulador y repetir el paso 2.
- [ ] **Step 4:** Fluidez en el emulador, orientativa: `adb shell dumpsys gfxinfo com.mesamagic.contador` tras 60 toques. Anotar el resultado sin darlo por válido para la tablet.
- [ ] **Step 5:** `docs/instalar.md`: copiar el APK, permitir la instalación y la advertencia de que actualizar exige usar este mismo PC. `docs/prueba-en-la-tablet.md`: lista de lo que solo se puede comprobar allí: versión de Android, legibilidad desde los seis sitios, seis personas tocando a la vez, gestos de Samsung con varios dedos, fluidez y batería tras una hora.
- [ ] **Step 6:** Ejecutar todas las pruebas, con y sin emulador → todas correctas. Commit «feat: APK del contador».

## Cobertura de la especificación

| Apartado | Tarea |
| --- | --- |
| 2. Condiciones | 1, 13 |
| 4. Formatos, contar, contadores | 2, 8, 9 |
| 4. Nueva partida, sitios y turnos | 3, 6, 10 |
| 4. Radiación, perder y ganar | 3, 9 |
| 4. Historial, deshacer y guardado | 3, 4, 5, 11 |
| 7. Aspecto y movimiento | 7, 8, 12 |
| 10. Criterios del contador | 6, 13 |
| 5, 6 y el resto de 7 y 10 | Plan del árbitro |
