# Moneda y dados: plan de construcción

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tirar una moneda, un dado o elegir un rival al azar sin salir de la mesa, y que cada tirada quede en el historial.

**Architecture:** Una tirada es un cambio más de la partida, `Tirada`, que no altera ningún número ni se puede deshacer. La mesa guarda solo si la barra de dados está abierta; el resultado que enseña es la última tirada hecha desde que se abrió. El giro es un adorno: el resultado ya está decidido y apuntado.

**Tech Stack:** El que ya hay, sin librerías nuevas.

**Spec:** `docs/superpowers/specs/2026-12-22-contador-vidas-magic-design.md`, apartado 4, «Moneda y dados». Maqueta aprobada, láminas 6 a 8: https://claude.ai/artifact/VdzH24aVM3JqJzYdpXbYsx

## Global Constraints

- Las del plan `2026-12-22-mesa-vertical.md`.
- El nombre guardado del cambio es fijo: `tirada`. En la moneda, 1 es cara y 2 es sello.
- Con la barra de siempre, nada cambia de sitio salvo lo justo para que quepa el botón nuevo.

## Review Focus

1. **Tirar mientras otro suma vidas**: sus toques siguen contando como un solo cambio y su «−3» no desaparece. → Tarea 1
2. **Deshacer justo después de tirar**: anula el último cambio de verdad, no la tirada. → Tarea 1
3. **Doble toque en un dado**: una sola tirada. → Tarea 2
4. **Nombres de 16 letras** en el resultado de «Rival al azar»: caben. → Tarea 2
5. **La barra con aviso de radiación y nombre largo**, ahora con un botón más: se lee entera. → Tarea 2

## Tarea 1: La tirada en `juego`

**Archivos:** `juego/Partida.kt`, `Estado.kt`, `Acciones.kt`, `Historial.kt`, `MesaViewModel.kt`; pruebas en `juego/AzarTest.kt` (nuevo), `guardado/AlmacenTest.kt` y `MesaViewModelTest.kt`.

**Produce:**

- `enum class Azar(val caras: Int) { MONEDA(2), RIVAL(0), D4(4), D6(6), D8(8), D10(10), D12(12), D20(20) }`
- `Tirada(id, hora, que: Azar, resultado: Int)`: de 1 a `caras`; en `RIVAL`, el jugador.
- `Estado.posibles(que: Azar): List<Int>` y `Partida.tirar(que: Azar, azar: Random, hora: Long)`. Sin resultados posibles, devuelve la misma partida.
- `MesaViewModel.tirar(que: Azar)`.

- [x] Pruebas que fallan: salen todas las caras y ninguna otra; el rival nunca es quien tiene el turno ni alguien eliminado; sin rivales no pasa nada; tirar no cambia el estado; deshacer se salta la tirada; los toques seguidos se siguen agrupando con una tirada en medio; textos del historial y grupo correcto tras deshacer un turno; guardar y leer; una partida con solo tiradas se cambia por otra sin preguntar ni archivarla.
- [x] Construirlo y ver que pasan con `gradlew testDebugUnitTest`.
- [x] Commit.

## Tarea 2: Botón, barra de dados y resultado

**Archivos:** `mesa/Azar.kt` (nuevo), `mesa/Mesa.kt`, `mesa/Panel.kt`, `mesa/Registro.kt`, `dibujo/Iconos.kt`, `dibujo/Vidrio.kt`; pruebas en `mesa/AzarTest.kt` (nuevo) y `mesa/DosTest.kt`.

**Usa:** todo lo de la tarea 1.

- [x] Pruebas que fallan: el resultado que se ve es el apuntado; tocarlo tira otra vez; dos toques seguidos son una tirada; cerrar devuelve la barra y no enseña el resultado viejo al volver a abrir; «Rival al azar» solo con dos rivales o más; ningún botón se pisa ni se sale en las tres mesas; un nombre de 16 letras cabe; los textos de la barra de siempre caben.
- [x] Construirlo, pasar las pruebas y commit.

## Tarea 3: Repaso final

- [x] Todas las pruebas, con y sin emulador, y capturas de 2, 4 y 6 jugadores comparadas con la maqueta.
- [x] `README.md` y `docs/prueba-en-la-tablet.md` al día.
- [x] Revisar la rama entera y generar el APK. No se une a `main` ni se sube sin que la persona lo pida.
