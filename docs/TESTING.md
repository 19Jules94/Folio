# Folio Backup

Ejecutar `gradlew.bat --offline assembleDebug test lint assembleDebugAndroidTest` y usar los comandos de instalación incremental y `am instrument` del bloque de reproducción en el AVD de pruebas FolioTablet.

- `BackupTest` comprueba la ida y vuelta lógica, la revisión de página 1, los conflictos, las referencias, archivos truncados, entradas duplicadas o inseguras, hashes y límites.
- `BackupStoreTest` comprueba los bloques v1 intactos, el snapshot de una página densa mientras hay escrituras pendientes, el guardado fallido, el rollback real de Room y las ediciones que llegan durante un commit.
- `FlowTest.backupThroughLocalDocumentPicker` exporta un cuaderno a Descargas mediante SAF, cancela una importación y la repite como copia. Comprueba el contenido recuperado y el remapeo del UUID con una biblioteca aislada. Este recorrido usa DocumentsUI de FolioTablet con el selector en inglés.
- Para comprobar SAF, exportar un cuaderno y la biblioteca, elegir un destino local y reimportar. Cancelar primero la confirmación y después importar como copia. Verificar los cuadernos en papelera, las carpetas, la última página y el zoom. Repetir la restauración en una biblioteca de pruebas vacía.

# 0.4.0 · Craft & Ink

Ejecutar en FolioTablet horizontal los comandos del bloque de reproducción inferior. FlowTest aísla los documentos de demostración en una base de pruebas. Los eventos sintéticos de dedo y punta no miden el hardware. Consultar BUILD_LOG.md para los resultados.

[Workspace](screenshots/v040/workspace.png) · [Vertical](screenshots/v040/portraitWorkspace.png) · [Creación](screenshots/v040/create.png) · [Ajustes](screenshots/v040/settings.png) · [Modo oscuro](screenshots/v040/dark-library.png)

[Atlas tras actualizar](screenshots/v040/atlas.png) · [Editor vertical](screenshots/v040/portrait.png) · [Páginas](screenshots/v040/editor.png) · [Continuidad](screenshots/v040/continuous.png) · [Dock](screenshots/v040/tools.png) · [Formas](screenshots/v040/shapes.png) · [Pausa](screenshots/v040/detected.png) · [Selección](screenshots/v040/selection.png) · [Editor oscuro](screenshots/v040/night.png)

## Pruebas físicas en Xiaomi Pad 6

1. Actualizar con la misma firma, sin desinstalar. Revisar Atlas u otro cuaderno anterior. Abrir ajustes, probar ambas orientaciones, tema y fuente grande.
2. Desactivar la escritura con dedo. Escribir con lápiz apoyando la palma, navegar con dedo, ampliar con dos. Activar luego la escritura táctil y repetir la navegación con dos dedos. Probar goma completa y parcial y deshacer.
3. Con bolígrafo, dibujar cada figura en un trazo y esperar 520 ms antes de levantar. Repetir con dedo. Mover antes de levantar para cancelar. Comparar al 100 % y al 200 %. Anotar tamaño, instrumento y umbral si falla.
4. Recorrer hojas, acercar el zoom y cambiar de orientación. Al final arrastrar hasta ver la indicación y soltar. Verificar una sola hoja, mismo papel y orientación. Duplicar, reordenar y comprobar la confirmación de borrado con páginas de prueba.
5. Hacer trazos consecutivos sin avisos de guardado, salir y reabrir. Comprobar contenido, punto de lectura y zoom. Ante error de escritura mantener la aplicación abierta y reintentar. Evaluar retardo, calor y accesibilidad con TalkBack.

## Histórico

# 0.2.1 · Validación el 17 de diciembre de 2026

En Windows y FolioTablet 36.1 se repitieron los comandos del bloque inferior con instalación incremental. Pasaron 40 pruebas JVM (12 de dominio, 8 de experiencia, 3 de migración, 11 de reconocimiento y 6 de selección) y 7 instrumentadas en 44,357 s. Las pruebas automatizadas usan datos aislados y eventos sintéticos.

- Pausa sin más eventos, seis tipos, cancelación por movimiento, ACTION_CANCEL, cambio de herramienta y opción desactivada. Conversión por lazo al 125 %, historial y selección mixta.
- Creación, favoritos, papelera, restauración, regreso a la página 2 de 3, ajustes y papel. Se revisaron las capturas en ambos temas y orientaciones.
- Continuidad con Atlas de 0.2.0, pasando por compilaciones intermedias de código 2 y actualización al código 3. Se conservaron la A, la figura girada y el zigzag. Comparar [antes](screenshots/v021/atlasBefore.png) y [después](screenshots/v021/portrait.png).

[Workspace](screenshots/v021/workspace.png) · [Creación](screenshots/v021/create.png) · [Pausa](screenshots/v021/detected.png) · [Selección](screenshots/v021/selection.png) · [Formas](screenshots/v021/shapes.png) · [Ajustes](screenshots/v021/portraitSettings.png) · [Oscuro](screenshots/v021/dark-library.png)

En Xiaomi actualizar sin desinstalar. Abrir una página antigua y probar cada figura con punta y con escritura táctil, a distintos aumentos. Esperar la propuesta, soltar, deshacer y rehacer. Repetir moviendo antes de soltar. Comparar con la conversión manual. Escribir palabras con bucles y apoyar la palma. Rotar, esperar Guardado, cerrar y verificar al volver.

## Histórico y comandos de reproducción

# 0.2.0 · Validación el 17 de diciembre de 2026

Windows 11 y FolioTablet, Android 16, imagen 36.1. Se ejecutaron 32 pruebas JVM y 5 instrumentadas con cero fallos. Para conservar la instalación se usó el runner directo en el AVD, sin tareas de desinstalación.

```powershell
.\gradlew.bat assembleDebug test lint assembleDebugAndroidTest
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5560 shell am instrument -w dev.folio.test/androidx.test.runner.AndroidJUnitRunner
```

Sustituir el puerto por el del emulador de pruebas. Usar una tablet virtual en horizontal. No instalar el paquete de pruebas en hardware personal.

| Suite | Cobertura y resultado |
|---|---|
| DomainTest | 12 correctas, regresiones previas |
| MigrationTest | 3 correctas, página v1, mixta y revisión desconocida |
| SelectionTest | 6 correctas, cruce, paridad, selección mixta, transformaciones, historial y conversión |
| RecognitionTest | 11 correctas. Seis clases con tres tamaños, tres ángulos, ruido reproducible, inversión y muestreo desigual. Rechazo de contornos incompletos, oscilaciones, ambigüedad, baja confianza y trazos cortos |
| FlowTest | 5 correctas. Biblioteca y edición clásica, recuperación, migración de base antigua, holdOnCanvas y smartEditor |

El recorrido táctil confirma las seis conversiones, reanudación del trazo, reconocimiento desactivado, deshacer y rehacer, círculo manual con relleno, lazo de figuras y lápiz, traslado de grupo, zoom y cambio de página. Los datos son sintéticos. Se comprobó aparte la actualización de la app anterior con Atlas, el giro y la escala por tiradores, el relleno, cierre forzado tras guardar y reapertura vertical. [Galería real](screenshots/v02).

En Xiaomi quedan pendientes el gesto de pausa con presión real, variaciones de velocidad y temblor, falsos positivos sobre letras, precisión de tiradores, rechazo de palma, multiventana, TalkBack y rendimiento. Probar también el flujo en español y comprobar que la versión instalada acepta la firma local.

---

## Registro anterior de 0.1.0

# Validación · 17 diciembre 2026

Ejecutar `./gradlew test` y `./gradlew lint`. Para instrumentación conectar exclusivamente una tablet virtual de pruebas, desbloqueada y en horizontal, y ejecutar `./gradlew connectedDebugAndroidTest`. En Windows usar .\gradlew.bat. No ejecutar contra dispositivos de uso diario. La tarea de Android puede desinstalar la app al finalizar.

- DomainTest, 12 pruebas correctas. Creación, duplicación de página, nombres, transformación, presión, suavizado, cruces, punto aislado, deshacer/rehacer, invalidación de rehacer y ciclo JSON.
- FlowTest.recovery, correcta. Escritura por la cola real en una base temporal, cierre, reapertura, comparación de metadatos, preferencias, duplicado y puntos, borrado y nueva lectura.
- FlowTest.notebook, correcta. Base en memoria aislada, carpeta, portada, papel, editor, pluma, color, dedo, trazo, historial, borrador, segunda página, navegación y tema oscuro. La prueba toma capturas con UiAutomation. Para conservarlas, ejecutar los APK de app y androidTest con adb install y am instrument, y extraer Android/data/dev.folio/files antes de desinstalar.
- Verificación adicional con base normal y cierre forzado después de guardar. La tablet virtual mostró el cuaderno y el trazo al reabrir en vertical. [Resultado](screenshots/reopened.png).
- Inspección visual en Pixel Tablet virtual, Android 16, imagen 36.1, 2560 × 1600 y 1600 × 2560, densidad 320. Revisados biblioteca vacía y con cuaderno, creación, editor, panel de páginas, ajustes y modo oscuro. Corregidos el rótulo partido en miniatura, el fondo del buscador, la ocultación del teclado y el contraste de la barra de estado. La captura de reapertura precede al último ajuste de contraste. [Galería](screenshots).

## Pendiente en Xiaomi Pad 6

1. Registrar versión Android, modelo del lápiz y frecuencia elegida. Probar líneas lentas, escritura rápida, puntos, presión progresiva e inclinación con pluma y lápiz.
2. Apoyar la palma antes, durante y después del trazo. Confirmar cancelación sin marcas y comprobar gestos con dos dedos. Repetir con escritura táctil.
3. Medir latencia y tiempos de fotograma en documento largo. Verificar coincidencia tras zoom, rotación y pantalla dividida. Probar cierres durante escrituras y almacenamiento lleno.
4. Recorrer español e inglés con TalkBack y fuente grande. Probar tamaños, colores personalizados, búsqueda, favoritos, renombrado y eliminación con confirmación. No hay certificación de accesibilidad.
