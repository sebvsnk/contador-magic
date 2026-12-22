# Ilustración del comandante: plan de construcción

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que la ilustración del comandante elegido llene el cristal de cada jugador, sin que contar vidas dependa de la red.

**Architecture:** Un paquete nuevo, `cartas`, habla con Scryfall y guarda las ilustraciones en la app. `Jugador` recuerda la carta elegida. «Nueva partida» enseña los candidatos y el panel dibuja la ilustración en lugar del cristal; si no la hay, dibuja lo de siempre.

**Tech Stack:** El que ya hay. Sin librerías nuevas: `HttpURLConnection`, `BitmapFactory` y kotlinx.serialization.

**Spec:** `docs/superpowers/specs/2026-12-22-contador-vidas-magic-design.md`, apartado 4, «Ilustración del comandante».

## Global Constraints

- Las del plan `2026-12-22-contador-completo.md`, salvo «Sin permisos en el manifiesto»: ahora se pide `INTERNET`.
- El repositorio es público: ni ilustraciones ni datos de cartas de Scryfall. Las pruebas usan cartas inventadas con la forma de sus respuestas.
- `User-Agent: LifeCounter/1.0` en **todas** las peticiones, también las de imágenes: el de Android por defecto lleva el modelo de la tablet.
- Como mucho una búsqueda cada 550 ms y solo tras 350 ms sin escribir. Mínimo 3 letras.
- Consulta: `/cards/search?q=<palabras> is:commander lang:any&unique=cards&order=edhrec`. Las palabras van sin comillas, porque con ellas «yshtola» no encuentra «Y'shtola», y limpias de sintaxis: un guion delante devuelve 3.923 cartas.
- Empezar una partida y guardarla nunca esperan a la red.
- Pruebas de pantalla solo en el emulador `Tab_S10_FE`, nunca en la tablet: borran la partida guardada.

## Review Focus

1. **Wifi con página de acceso** (hotel, tienda de juegos): responde 200 con HTML. Se trata como falta de conexión y no se guarda como ilustración. → Tareas 1 y 2
2. **Partida guardada con la versión anterior**: se abre igual. → Tarea 3
3. **El teclado añade un espacio al nombre elegido**: la ilustración no se pierde. → Tarea 3
4. **Borrar y volver a escribir deprisa**: no salen los candidatos de un texto viejo. → Tarea 3
5. **Ilustración con otras proporciones**: cubre el cristal sin deformarse ni dejar huecos. → Tarea 5

## Archivos

| Archivo | Responsabilidad |
| --- | --- |
| `cartas/Red.kt` | Pedir una dirección por internet |
| `cartas/Scryfall.kt` | Buscar comandantes |
| `cartas/Ilustraciones.kt` | Descargar y guardar ilustraciones |
| `dibujo/Encuadre.kt` | Dónde se coloca la ilustración en cada sitio |
| `mesa/Galeria.kt` | Ilustraciones listas para dibujar |
| `mesa/Candidatos.kt` | La lista de cartas de «Nueva partida» |
| Se modifican | `juego/Partida.kt`, `guardado/Almacen.kt`, `MesaViewModel.kt`, `MainActivity.kt`, `mesa/Nueva.kt`, `mesa/Mesa.kt`, `mesa/Panel.kt`, `AndroidManifest.xml` |

---

### Task 1: Buscar comandantes

**Files:** Create `cartas/Red.kt`, `cartas/Scryfall.kt`. Modify `juego/Partida.kt`. Test: `cartas/ScryfallTest.kt`.

**Interfaces — Produces:**
- `data class Arte(val id: String, val url: String, val artista: String)` en `juego/Partida.kt`, `@Serializable`
- `class Respuesta(val codigo: Int, val cuerpo: ByteArray)`; `fun interface Red { fun pedir(url: String): Respuesta }`, que lanza `IOException` sin conexión; `object Internet : Red`
- `data class Candidato(val nombre: String, val arte: Arte)`
- `class Scryfall(red: Red, io: CoroutineDispatcher, ahora: () -> Long)` con `suspend fun buscar(texto: String): List<Candidato>`, que lanza `IOException`
- `fun palabras(texto: String): String` y `const val MIN_LETRAS = 3`

- [ ] Pruebas que fallan: el nombre en español si la carta es `es` y en inglés si no; la primera cara en las de dos; se descartan las que tienen `image_status` distinto de `lowres` y `highres_scan`; como mucho 20; 404 da una lista vacía; 500 y HTML con código 200 dan `IOException`; dos búsquedas seguidas se separan 550 ms; la misma no se repite; `palabras("-Krenko, Mob Boss")` es `Krenko Mob Boss`, `palabras("y’shtola")` es `y'shtola`, `palabras("Minsc & Boo or t:elf")` es `Minsc Boo t elf`.
- [ ] Implementar y pasar `./gradlew testDebugUnitTest --tests "*ScryfallTest"`.
- [ ] Commit: `feat: buscar comandantes en Scryfall`

### Task 2: Guardar ilustraciones

**Files:** Create `cartas/Ilustraciones.kt`. Test: `cartas/IlustracionesTest.kt`.

**Interfaces — Consumes:** `Red`, `Arte`. **Produces:** `class Ilustraciones(elegidas: File, vistas: File, red: Red, io: CoroutineDispatcher)` con `suspend fun miniatura(arte: Arte): File?`, `suspend fun elegida(arte: Arte): File?` y `suspend fun olvidar(arte: Arte)`. Lanzan `IOException` si conviene reintentar y devuelven `null` si no la hay.

- [ ] Pruebas que fallan: se descarga una sola vez, también en otra instancia; la elegida aprovecha la miniatura ya vista sin usar la red; 404 da `null`; un HTML con código 200 da `IOException` y no deja archivo; sin conexión da `IOException` y al volver se descarga.
- [ ] Implementar, escribiendo en un temporal y moviéndolo de golpe, y pasar `--tests "*IlustracionesTest"`.
- [ ] Commit: `feat: guardar las ilustraciones en la app`

### Task 3: Elegir comandante, sin pantalla

**Files:** Modify `juego/Partida.kt`, `guardado/Almacen.kt`, `MesaViewModel.kt`, `MainActivity.kt`, `AndroidManifest.xml`. Test: `MesaViewModelTest.kt`, `guardado/AlmacenTest.kt`.

**Interfaces — Consumes:** `Scryfall.buscar`, `Ilustraciones`. **Produces:**
- `Jugador(nombre, comandante, arte: Arte? = null)`; `Almacen.leerAjustes(): Ajustes`, `guardarAjustes(a)`; `data class Ajustes(val ilustraciones: Boolean = true)`
- `enum class Fase { BUSCANDO, HECHA, SIN_RED }`; `data class Busqueda(val jugador: Int, val fase: Fase, val candidatos: List<Candidato>)`; `Ui.busqueda: Busqueda?` y `Ui.ilustraciones: Boolean`
- `MesaViewModel(almacen, reloj, azar, disco, scryfall, ilustraciones)` con `escribirComandante(jugador, texto)`, `buscarComandante(jugador)`, `elegir(jugador, candidato)`, `dejarDeBuscar()` y `ponerIlustraciones(si)`

- [ ] Pruebas que fallan: una partida guardada como texto con el formato anterior se lee; los ajustes se recuerdan y un archivo dañado da los de fábrica; escribir deprisa hace una sola búsqueda con el último texto; elegir pone nombre y `arte` y cierra la lista; un espacio final no quita el `arte` y otra letra sí; borrar mientras se busca no deja candidatos; sin red queda `SIN_RED` y `empezar` funciona; con la red colgada, `empezar` cambia de pantalla y guarda; con las ilustraciones quitadas no se pide nada; Modern no guarda `arte`.
- [ ] Implementar y pasar todas las pruebas sin tablet.
- [ ] Commit: `feat: recordar la carta elegida como comandante`

### Task 4: Los candidatos en «Nueva partida»

**Files:** Create `mesa/Candidatos.kt`, `mesa/Galeria.kt`. Modify `mesa/Nueva.kt`, `MainActivity.kt`. Test: `mesa/NuevaTest.kt`, `mesa/Prueba.kt`, `TecladoTest.kt`.

**Interfaces — Produces:** `class Galeria(ilustraciones: Ilustraciones)` con `@Composable fun elegida(arte: Arte?): ImageBitmap?` y `@Composable fun miniatura(arte: Arte): ImageBitmap?`. Si falla la red, `elegida` reintenta cada 30 s.

- La lista tapa la columna izquierda entera y acaba donde empieza el teclado; no sube con la mesa pequeña.
- Fila: miniatura de 96 × 70, nombre y artista. Descripción: «Elegir <nombre>».
- Textos: «Comandante de <jugador>», «Sin ilustración» (cierra), «Buscando…», «No hay ningún comandante con ese nombre. Prueba con menos letras o en inglés.», «No hay conexión con Scryfall. Puedes empezar igualmente, sin ilustración.»
- Ajuste: «Ilustraciones», con «Sí» y «No» como los números de jugadores.
- [ ] Pruebas que fallan: escribir enseña los candidatos y tocar uno cambia el campo y cierra la lista; sin red sale el aviso y se puede empezar; con «No» no sale nada; con el teclado abierto se ven enteros al menos tres candidatos.
- [ ] Implementar y pasar las pruebas de pantalla de la clase.
- [ ] Commit: `feat: elegir el comandante entre sus cartas`

### Task 5: La ilustración en la mesa

**Files:** Create `dibujo/Encuadre.kt`. Modify `mesa/Panel.kt`, `mesa/Mesa.kt`. Test: `dibujo/EncuadreTest.kt`, `mesa/IlustracionTest.kt`.

**Interfaces — Consumes:** `Galeria.elegida`. **Produces:** `class Encuadre(val x: Float, val y: Float, val ancho: Float, val alto: Float)` y `fun encuadre(s: Sitio, ancho: Int, alto: Int): Encuadre`, con el origen en el centro del número.

- Ancho: `max(medio, anchoPanel − medio) × 2 + 40`, o lo que haga falta para cubrir 212 de alto. Cara a 42, o a 62 si el panel queda bajo el rosetón.
- Número: `CREMA`, borde `PLOMO` de 14 (7 por fuera), cuerpo × 0,8 y 8 más abajo. Aviso: borde de 7. Crédito: 13, línea de 18, en `y = 188`, 7 a la derecha del borde.
- Velo: `PLOMO` sobre la ilustración, el de siempre sobre la repisa.
- [ ] Pruebas que fallan: valores de la maqueta para seis jugadores; una ilustración apaisada y otra vertical cubren sin deformarse; en pantalla, la ilustración sale con su artista, desaparece al quedar eliminado, vuelve al deshacer y al poner «Sí», y no sale con «No» ni sin descargar.
- [ ] Implementar y pasar las pruebas.
- [ ] Commit: `feat: la ilustración del comandante en la mesa`

### Task 6: Comprobar y documentar

- [ ] Todas las pruebas, sin tablet y en el emulador.
- [ ] En la app de verdad, con internet: elegir los seis comandantes de la maqueta, capturar la mesa y compararla con la versión 2. La captura no se guarda en el repositorio.
- [ ] `README.md` (qué hace, estructura, licencias) y `docs/prueba-en-la-tablet.md` (leer los números desde los seis sitios, fluidez).
- [ ] Commit: `docs: ilustraciones de los comandantes`
