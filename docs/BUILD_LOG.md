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
