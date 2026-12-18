# 0.5.0 · Folio Backup · 18 diciembre 2026

En Windows, `gradlew.bat --offline assembleDebug test lint assembleDebugAndroidTest` terminó correctamente. Pasaron 56 pruebas JVM. Lint registró 0 errores y los 9 avisos previos. Se usaron el wrapper, el SDK y las dependencias de la instalación existente.

En FolioTablet 36.1 pasaron las 18 pruebas instrumentadas en 59,332 s con `am instrument` tras actualizar ambos APK mediante `install -r`. El recorrido SAF guardó un `.folio` en Descargas, canceló una importación y recuperó el cuaderno como copia. Room restauró una biblioteca aislada, revirtió un error del índice y confirmó un snapshot con escrituras pendientes y una página densa. El emulador se cerró al terminar. La validación física sigue pendiente.

`aapt` confirmó `dev.folio` 0.5.0 (5). `apksigner` verificó la firma v2 con el mismo certificado que en el APK instalado de 0.4.0. SHA-256 del APK debug `5E7CA839588758D91CA9A5F1AF0E8891D7A96CCF9B725849A341D0C2164D1604`.

# 0.4.0 · Craft & Ink · 17 diciembre 2026

Estado inicial f398c4f. assembleDebug y test con --rerun-tasks correctos. Se conservaron Kotlin 2.4.21, AGP 9.5.3, Gradle 9.8.1, Room 2.8.5, SDK 37.2 y Compose BOM 2026.12.00. Inter local bajo OFL. Sin bibliotecas nuevas.

El primer incremento dio un error de receptor de maxWidth, corregido con ámbito explícito. Las pruebas nuevas de creación y reintento fallaron inicialmente por recorrido insuficiente y por contar una actualización idéntica. Se separó llegar al final de tirar para crear y se verificó la deduplicación. La revisión de capturas reveló desbordamiento de la cabecera con zoom, recorte de colores y una prueba de tema sin cambio efectivo. Se corrigieron y se repitió la suite.

Verificación final con gradlew.bat assembleDebug assembleDebugAndroidTest test lint. 46 pruebas JVM correctas y 12 de Android correctas en 60,985 s con am instrument. Lint con 0 errores y 9 avisos (4 de versiones, 3 de KTX, copia de seguridad y calificador de recursos). FolioTablet 36.1, GPU host. Actualización install -r desde 0.2.1, con incrementos de desarrollo. Se revisó Atlas en ambos sentidos y la suite usa datos aislados. Emulador apagado al finalizar.

Una muestra de arranque en frío de 1381 ms y gfxinfo durante dos toques sobre los controles de zoom. De 103 fotogramas, 4 lentos (12 por criterio antiguo), p50 17 ms y p95 25 ms. No mide la latencia de escritura.

APK debug en app/build/outputs/apk/debug/app-debug.apk de 15 026 904 bytes. aapt confirmó dev.folio 0.4.0 (4). apksigner verificó firma v2 y certificado idéntico a 0.2.1. SHA-256 del APK `0D80090DADE58B60EE1D34EA1FB9B330A4ACC12EC527ADADC2D4A342DC641A43`.

# Folio 0.2.1 · 17 diciembre 2026

La línea base 0.2.0 pasó assembleDebug y test con --rerun-tasks (32 pruebas). Sin cambios de dependencias. Se corrigieron errores de lint de localización e indentación. Verificación final con `gradlew.bat assembleDebug assembleDebugAndroidTest test lint` correcta. 40 pruebas JVM y 7 instrumentadas correctas. Lint con cero errores y ocho avisos (cuatro de versiones, copia de seguridad, calificador de recursos y dos sugerencias de Canvas).

- APK debug en `app/build/outputs/apk/debug/app-debug.apk` de 14 490 506 bytes. aapt confirmó dev.folio 0.2.1 (3).
- SHA-256 del APK `EB9A258A253447D62194EA2FDC108A42C55B5EFB8EFEE75586C28E2FF57F820C`.
- apksigner verificó firma v2 y el mismo certificado que en 0.2.0, SHA-256 `e3b9155ad6b0e39c4406b8bb5468b8bf9c8fba0b72c44c101551acd1f66b15d6`.

El emulador con SwiftShader terminó inesperadamente dos veces durante las pruebas. Tras reiniciar, pm path no devolvía ruta y se reinstaló con install -r. Sin desinstalar ni borrar datos. Con gráficos host y Vulkan desactivado se completó la suite. Causa sin aislar.

Una muestra de arranque en frío (am start -W) dio 1327 ms. Tras reiniciar gfxinfo y deslizar en la biblioteca, 2 de 50 fotogramas se marcaron como lentos (criterio antiguo 50/50), p50 23 ms y p95 34 ms. Muestra corta de depuración virtual, insuficiente para valorar escritura en la tablet.

# Folio 0.2.0 · 17 diciembre 2026

**Auditoría previa**. master sin commits. Los 58 archivos iniciales se conservaron en .recovery-v010/source.tar y el APK en .recovery-v010/folio.apk, ignorados por Git. SHA-256 de la versión anterior coincide con el registro original. Sin modificaciones de dependencias ni instalaciones de software. Compilación de 0.1.0 con --rerun-tasks, 12 pruebas JVM y 2 instrumentadas correctas, lint sin errores.

**Incrementos**. Se compiló y ejecutó test al integrar el modelo, la selección, el reconocimiento y el editor. Actualización con adb install -r sobre el emulador sin desinstalar. Atlas conservó la letra A dibujada con tres trazos y el papel punteado. Las pruebas instrumentadas siguientes usaron una base aislada. El AVD se apagó al terminar.

**Verificación final**. assembleDebug assembleDebugAndroidTest test lint terminó correctamente en 11 s. 32 pruebas JVM, 5 instrumentadas en 48,079 s mediante am instrument. Lint con 0 errores y 8 avisos referentes a versiones disponibles, fullBackupContent, calificador v26 y sugerencias de extensiones de Canvas. Se conservan las versiones del catálogo anterior.

**Rendimiento exploratorio**. dumpsys gfxinfo tras reiniciar los contadores y trazar tres líneas mediante input swipe en el emulador WHPX con SwiftShader. Antes de la caché RenderNode, 65 de 82 fotogramas tardíos, p50 44 ms y p95 69 ms. Después, 63 de 79, p50 46 ms y p95 61 ms. Las páginas no tenían exactamente la misma carga y las series son cortas. No se demuestra una mejora concluyente ni se mide latencia lápiz-pantalla.

**Artefacto**. app/build/outputs/apk/debug/app-debug.apk, 14 280 874 bytes. SHA-256 0336EE15CEA1003C4C52D17A4B190DA17DB786032DB3DE6C1A46FDB26D8AAB83. aapt informa dev.folio, versión 0.2.0 (2), mínimo 26 y objetivo 37. apksigner verify confirmó el mismo certificado v2 en ambas compilaciones, SHA-256 e3b9155ad6b0e39c4406b8bb5468b8bf9c8fba0b72c44c101551acd1f66b15d6.

---

# Registro · 17 diciembre 2026

Windows 11, PowerShell, repositorio vacío en master, sin dispositivos físicos. Android Studio AI-262.10968.63.2623.17128235 y JBR 25.0.4.1. Variables limitadas a procesos. Se añadieron con autorización las plataformas 37.0 y 37.2 y Build Tools 37.0.0. Se creó FolioTablet con avdmanager e imagen instalada 36.1, WHPX y renderizado SwiftShader. AVD local ignorado por Git y apagado al finalizar.

| Comprobación | Resultado |
|---|---|
| Gradle wrapper oficial, --version, projects | 9.8.1, raíz Folio y :app |
| assembleDebug inicial | SDK 37.0 rechazado por Compose UI 1.13.1, resuelto con 37.2 |
| assembleDebug base, persistencia, biblioteca y editor | Correctos tras el cambio |
| test | 12 correctas, ninguna omitida |
| lint | Atributo de splash movido a values-v31. Al quitar el sufijo v26 del mipmap falló el enlace incremental, se restauró. Final 0 errores, 7 avisos |
| connectedDebugAndroidTest | Primera ejecución 1 fallo por semántica de AndroidView. Corregida. Final 2 correctas, 0 omitidas en 23,299 s de pruebas |
| assembleDebug test lint final | BUILD SUCCESSFUL, 15 s, 54 tareas |
| adb install, am start y am instrument | Instalación, arranque y recorrido correctos en emulador |
| apksigner verify y aapt dump badging | Firma v2 válida, un firmante, dev.folio 0.1.0 (1), mínimo 26, objetivo 37 |

Avisos de lint por versiones disponibles de Gradle, plugins Compose y Serialization, biblioteca JSON, atributo fullBackupContent, calificador v26 y sugerencia Canvas.withTranslation. También hay avisos de API obsoleta en BasicTextField y createAndroidComposeRule, y avisos del JBR sobre acceso nativo.

APK en `app/build/outputs/apk/debug/app-debug.apk`, 13 726 005 bytes. SHA-256 de esta compilación local `25B36061633EEF0C44240F6D527FEF38A605BCE4D7B4F78983E929FDFA77BC07`. No versionar el APK ni el certificado debug.
