# Mesa vertical y contadores de los tres puntos: plan de construcción

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que la mesa de dos se vea en vertical, o de izquierda a derecha con la tablet en horizontal, y que los contadores secundarios solo estén en pantalla cuando alguien los elige.

**Architecture:** `juego` guarda qué contadores ha elegido cada jugador como dos cambios nuevos, `Elegido` y `Vaciado`; lo demás se calcula, como hasta ahora. Las medidas de un panel salen de `Sitio`, con un juego por disposición. Con dos jugadores hay dos disposiciones y un botón para cambiar. La vertical es un lienzo de 800 × 1280 dibujado girado: la pantalla sigue bloqueada en horizontal, así que no depende de cómo trate Samsung la orientación.

**Tech Stack:** El que ya hay, sin librerías nuevas.

**Spec:** `docs/superpowers/specs/2026-12-22-contador-vidas-magic-design.md`, apartado 4, «Sitios y turnos» y «Tres puntos». Maqueta aprobada: https://claude.ai/artifact/VdzH24aVM3JqJzYdpXbYsx

## Global Constraints

- Las de los planes `2026-12-22-contador-completo.md` y `2026-12-22-imagen-comandante.md`.
- Con 3 a 6 jugadores nada cambia de sitio salvo la fila de contadores.
- Los nombres guardados de los cambios son fijos: `elegido` y `vaciado`.
- Zonas de toque de 40 unidades o más, como las casillas de daño con seis jugadores.
- Pruebas de pantalla solo en el emulador `Tab_S10_FE`, nunca en la tablet: borran la partida guardada.

## Review Focus

1. **Partida guardada con la versión anterior**, con veneno o radiación: se abre y esos contadores se ven. → Tarea 1
2. **Deshacer con la tira de un contador abierta**: no reaparece solo ni queda un valor fantasma. → Tareas 1 y 2
3. **Pasar turno con maná de varios jugadores y deshacerlo**: vuelve todo, por colores. → Tarea 1
4. **Los nueve contadores elegidos con seis jugadores**: ninguno se sale del panel ni se pierde. → Tarea 2
5. **Tocar en la mesa girada**: cada mitad suma o resta a quien toca, también cerca de la barra. → Tarea 3

## Tarea 1: Contadores elegidos en `juego`

**Archivos:** `juego/Formato.kt`, `Partida.kt`, `Estado.kt`, `Acciones.kt`, `Historial.kt`; pruebas en `juego/ExtrasTest.kt` y `guardado/AlmacenTest.kt`.

**Produce:**

- `Contador` gana `TESOROS, MANA, ENERGIA, EXPERIENCIA, PISTAS, COMIDA, TORMENTA`; `enum class Mana { BLANCO, AZUL, NEGRO, ROJO, VERDE, INCOLORO }`.
- `Formato.fijos: List<Contador>` (daño e impuesto, si los tiene) y `Formato.extras: List<Contador>`, en el orden del menú.
- `Elegido(id, hora, jugador, contador, si: Boolean)` y `Vaciado(id, hora, jugador)`.
- `Partida.elegir(jugador, contador, hora)`, `Partida.quitar(jugador, contador, hora)` (solo a 0) y `Partida.vaciarMana(jugador, hora)`. Si no hay nada que hacer, devuelven la misma partida.
- `EstadoJugador.elegidos: List<Contador>`, en el orden en que se eligieron, y `EstadoJugador.mana: List<Int>`. `valor(MANA)` es el total; `valor(MANA, color.ordinal)`, el de un color. `ajustar` pide `origen` también para el maná.

- [x] Escribir las pruebas y ver que fallan: elegir empieza en 1 y el maná en 0; elegir dos veces no hace nada; quitar solo a 0; ajustar un contador sin elegir lo pone; pasar turno vacía maná y tormenta de todos y deshacer los devuelve; vaciar es un solo cambio; Pauper no tiene radiación ni experiencia; textos del historial; guardar y leer los cambios nuevos; una partida guardada sin ellos se lee igual.
- [x] Construirlo y ver que pasan con `gradlew testDebugUnitTest`.
- [x] Commit.

## Tarea 2: Menú, fichas y maná

**Archivos:** `dibujo/Iconos.kt`, `dibujo/Sitio.kt` (`Reparto`), `mesa/Fichas.kt`, `mesa/Extras.kt` (nuevo), `mesa/Mesa.kt`, `mesa/Registro.kt`, `mesa/Nueva.kt`, `MesaViewModel.kt`; pruebas en `mesa/ExtrasTest.kt` y las que buscaban veneno y radiación a la vista.

**Usa:** todo lo de la tarea 1. **Produce:** `Abierto.Menu` y `Abierto.Mana`; `MesaViewModel.elegir`, `quitar` y `vaciarMana`; `tarta(mana: List<Int>): List<Capa>`.

- [x] Pruebas: al empezar no hay veneno a la vista; elegirlo lo deja a 1 en el panel de ese jugador y no en los demás; a 0 sale «Quitar»; el maná se suma por colores; con seis jugadores y todos elegidos, ninguna ficha se sale del panel ni pisa a otra, y el menú enseña el valor de todos.
- [x] Construirlo, pasar las pruebas y commit.

## Tarea 3: Mesa vertical

**Archivos:** `dibujo/Sitio.kt` (`Medidas`), `dibujo/Encuadre.kt`, `mesa/Panel.kt`, `mesa/Mesa.kt` (`Barra`), `mesa/Nueva.kt`, `MainActivity.kt` (`Lienzo`); pruebas `SitioTest`, `EncuadreTest`, `mesa/VerticalTest.kt`.

**Produce:** `Disposicion { FILAS, VERTICAL, LADO }`, `disposicion(jugadores, vertical)`, `sitios(n, disposicion)`, `Sitio.medidas: Medidas`, `Lienzo(vertical: Boolean)`, `Ajustes.vertical` y `MesaViewModel.girarMesa()`.

- [x] Pruebas: medidas de la maqueta (paneles de 800 × 592 en y 0 y 688, cristal de 428); la ilustración llena el ancho con la cara bajo el micrófono; las vidas quedan en el centro; el botón de girar cambia de mesa y se recuerda; tocar cerca de cada extremo suma y resta a quien corresponde; el número no pisa los signos; los textos de la barra caben; «Nueva partida» sigue en horizontal.
- [x] Construirlo, pasar las pruebas y commit.

## Tarea 4: Repaso final

- [x] Todas las pruebas, con y sin emulador, y capturas de 2, 4 y 6 jugadores comparadas con la maqueta.
- [x] `README.md` y `docs/prueba-en-la-tablet.md` al día; capturas del README si la mesa que enseñan ya no es así.
- [x] Revisar la rama entera y generar el APK. No se une a `main` ni se sube sin que la persona lo pida.
