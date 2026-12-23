# Instalar Mesa Magic en la tablet

El archivo que se instala es el APK de la [última versión](https://github.com/sebvsnk/contador-magic/releases/latest). Si lo creas tú, es `app/build/outputs/apk/release/app-release.apk`.

## La primera vez

1. Descarga el archivo en la tablet, o pásalo por cable, por Drive o como prefieras.
2. En la tablet, ábrelo desde **Mis archivos**.
3. Android avisará de que no permite instalar apps de esa fuente. Toca **Ajustes**, activa **Permitir desde esta fuente** y vuelve atrás.
4. Toca **Instalar**. Si Play Protect avisa de que no conoce la app, es normal: no viene de la tienda. Elige **Más detalles** y luego **Instalar de todos modos**.
5. Si aun así no deja instalarla, puede ser el **Bloqueador automático** de Samsung, que impide instalar apps de fuera de las tiendas. Ve a Ajustes › Seguridad y privacidad › Bloqueador automático, desactívalo e instala la app.
6. Al terminar, **vuelve a activar el Bloqueador automático** si lo quitaste y retira el permiso de instalar desde esa fuente. Mientras están así, la tablet acepta apps de cualquier origen. Ninguno de los dos hace falta para usar la app.

Necesita Android 13 o posterior.

## Actualizar

Se instala el archivo nuevo encima del anterior. La partida en curso se conserva.

La app va firmada con una clave que solo está en este PC (`C:\Users\Noir\.android\debug.keystore`). Si el archivo nuevo se crea en otro ordenador, Android lo rechazará. En ese caso hay que desinstalar la app, y se pierden la partida en curso y la anterior. Para evitarlo, guarda una copia de esa clave y no la compartas con nadie.

## Volver a crear el archivo

Desde la carpeta del proyecto:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew assembleRelease
```

## Qué guarda y qué no

- La app usa internet para dos cosas: las ilustraciones de los comandantes y el reglamento y las cartas del árbitro. A Scryfall le envía lo que se escribe en el campo «Comandante», nunca los nombres de los jugadores. Con «Ilustraciones: No», en «Nueva partida», no le envía nada.
- El micrófono solo se usa para preguntar al árbitro, y se pide permiso la primera vez. Si se elige dictar con internet, la voz va al servicio de dictado de la tablet, que suele ser el de Google. No tiene permiso para ver tus archivos.
- «Preguntar a Claude» le pasa la pregunta y el texto de las cartas a la app oficial de Claude, solo cuando se toca.
- Guarda la partida en curso y la anterior dentro de la propia tablet. Al desinstalarla se borran.
