# Vidrio líquido y mejor uso del espacio: plan de construcción

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** La mesa llega de borde a borde, con las ilustraciones enteras, y todo lo que se toca es vidrio del color de cada jugador.

**Architecture:** La barra y las repisas desaparecen. Cada panel dibuja su fondo a toda la altura y guarda una copia pequeña, a una unidad por píxel. Cada placa de vidrio es un `drawRect` con un `RuntimeShader` que lee esa copia, la desenfoca, la curva junto al borde y pone el tinte, el filo de luz y la sombra. No hay capas fuera de pantalla: animar algo no obliga a rehacer ningún desenfoque. Dónde va cada cosa lo decide `Reparto`, que no depende de Android y se comprueba con los números de la maqueta.

**Tech Stack:** El que ya hay, sin librerías nuevas. `RuntimeShader` existe desde Android 13, que es el mínimo de la app.

**Spec:** `docs/superpowers/specs/2026-12-22-contador-vidas-magic-design.md`, apartados 4 y 7. Maqueta aprobada «con color», láminas 13 y 15 a 18: https://claude.ai/artifact/VdzH24aVM3JqJzYdpXbYsx

## Global Constraints

- Las del plan `2026-12-22-mesa-vertical.md`.
- Las reglas del juego, lo guardado, «Nueva partida» y el historial no cambian.
- Letra: Grenze en las cifras y Alegreya en el resto, como hasta ahora.
- El nombre se lee con un contraste de 4,5:1 sobre cualquier ilustración.
- Quien pintó cada ilustración sigue nombrado en la mesa: lo pide Scryfall.

## Review Focus

1. **Un toque que cae entre dos botones de la isla** no resta ni suma vidas al panel que tiene debajo. → Tarea 4
2. **Los nueve contadores a la vez con seis jugadores**: se ven todos, sin pisarse, y las casillas no bajan de 40 unidades. → Tareas 2 y 3
3. **Un formato sin daño de comandante ni impuesto** no deja un muelle vacío de lado a lado. → Tareas 2 y 3
4. **Avisos que vivían en la barra** (no se puede guardar, quién gana, nadie en pie, el árbitro) siguen a la vista. → Tarea 4
5. **La ilustración llega tarde o cambia** con el vidrio ya dibujado: las placas pasan a doblar la nueva. → Tarea 1

## Tarea 1: El vidrio

**Archivos:** `mesa/Placa.kt` (nuevo), `dibujo/Vidrio.kt`, `dibujo/Encuadre.kt`; pruebas en `VidrioTest`, `EncuadreTest` y `mesa/PlacaTest.kt` (nuevo, con emulador).

**Produce:**

- `class Fondo(imagen: ImageBitmap, x, y)`: la copia del fondo y dónde empieza, en unidades del panel o de la mesa.
- `Modifier.vidrio(fondo, caja: Caja, radio, tinte: Tinte, velo: () -> Float, girado: Boolean)`.
- `vidrio(jugador, caido, grieta)` con facetas en los 360 grados y sin repisa.

- [x] Pruebas que fallan: con un fondo mitad negro y mitad blanco, dentro de la placa se ve el tinte, en el borde se ve lo de más adentro y fuera solo la sombra; al cambiar el fondo cambia la placa.
- [x] Construirlo, pasar las pruebas y commit.

## Tarea 2: El reparto

**Archivos:** `dibujo/Sitio.kt`, `dibujo/Reparto.kt` (nuevo); pruebas en `SitioTest` y `RepartoTest` (nuevo).

**Produce:**

- `Sitio` con `Medidas(alto, margen, muelle, nombre, hueco, tope)`: filas de 397, vertical de 637 y de lado de 800, separadas 6.
- `class Caja(x, y, ancho, alto)`.
- `class Reparto(sitio, elegidos: Int, marcas: Int, comandante: Boolean, impuesto: Boolean)` con `muelle`, `nombre`, `enMuelle`, `enNombre`, `enCinta`, los anchos de cada ficha y `hoja(alto, maximo)`.
- `fun numero(sitio, vida, tapa, ...)`: centro y tamaño de las vidas.

- [x] Pruebas que fallan, con los valores que salen de ejecutar la maqueta para 2 a 6 jugadores con 0, 5 y 9 contadores.
- [x] Construirlo, pasar las pruebas y commit.

## Tarea 3: Paneles, contadores y hojas

**Archivos:** `mesa/Panel.kt`, `mesa/Fichas.kt`, `mesa/Extras.kt`, `mesa/ACadaRival.kt`, `mesa/Botones.kt`; pruebas de `androidTest/mesa`.

- [x] La situación de cada jugador va en la segunda línea de su nombre: «Su turno», «Muele 3 por radiación», «Eliminado sin vidas», «Sigue en juego», «Gana la partida» o, si no hay nada que decir, su comandante. Tocarla hace lo que hacía el aviso.
- [x] El menú de los tres puntos enseña las trece opciones en una sola hoja.
- [x] Quien cae vuelve al cristal roto, como hasta ahora. La maqueta le ponía la ilustración en gris, pero Scryfall pide no quitarles el color.
- [x] El nombre del artista va en pequeño arriba a la izquierda: la maqueta lo había perdido.
- [x] Adaptar las pruebas que miran posiciones y pasarlas.
- [x] Commit.

## Tarea 4: La isla

**Archivos:** `mesa/Mesa.kt`, `mesa/Isla.kt` (nuevo), `mesa/Tirar.kt`; pruebas de `androidTest/mesa`.

- [x] Ronda, «Deshacer», «Historial», sol o luna, micrófono, dados, «Pasar turno» y los tres puntos con «Nueva partida» y «Girar la mesa».
- [x] Los avisos de la barra ocupan el sitio de la ronda, y el del árbitro, el de los botones de la derecha.
- [x] Commit.

## Tarea 5: Repaso final

- [x] Todas las pruebas, con y sin emulador, y capturas de 2, 4 y 6 jugadores comparadas con la maqueta.
- [x] Medir los fotogramas al pasar el turno, antes y después, en el emulador. En la tablet solo lo puede comprobar la persona.
- [x] `README.md`, la especificación y `docs/prueba-en-la-tablet.md` al día.
- [x] Revisar la rama entera y generar el APK. No se une a `main` ni se sube sin que la persona lo pida.
