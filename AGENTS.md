# Trabajo en Folio

Versión actual 0.2.1, dev.folio, versionCode 3. Leer docs/DESIGN_SYSTEM.md y docs/SMART_SHAPES.md. Conservar el contenido de la papelera hasta confirmación expresa y la última página por UUID. No mezclar los seis tipos reconocibles con las cuatro figuras exclusivamente manuales. Revisar docs/SMART_INK.md, DOCUMENT_MODEL.md, SHAPE_RECOGNITION.md y DATA_MIGRATION.md en docs antes de evolucionar el editor. No renombrar discriminadores de JSON sin migración. Conservar lectura de páginas v1 y v2. Probar actualización con adb install -r y el mismo certificado. No ejecutar tareas que desinstalen sobre la tablet o el emulador usado para pruebas de continuidad. Usar am instrument directamente en ese emulador. No añadir ML, PDF, servicios externos ni funciones de Refine en esta versión.

- Leer PLANS.md, docs/BUILD_LOG.md y docs/KNOWN_LIMITATIONS.md antes de cambiar código. Documentar decisiones en docs/adr.
- Priorizar escritura, calidad visual, estabilidad y recuperación local en Xiaomi Pad 6. Mantener el dominio sin Android y las muestras en coordenadas del papel. Probar reapertura de datos existentes antes de tocar el formato. No usar migración destructiva.
- Kotlin, Compose, catálogo y wrapper. Comprobar compatibilidad y versiones estables en fuentes oficiales antes de actualizar. No introducir red, analítica, servicios remotos ni funciones del roadmap sin encargo.
- Localizar textos en inglés y español. Revisar ventanas compactas, tablet en ambas orientaciones, tema oscuro, TalkBack y escalado.
- Ejecutar assembleDebug, test, lint y pruebas instrumentadas solo en emuladores autorizados. Diferenciar mediciones físicas y virtuales. Actualizar PLANS, registro de compilación y limitaciones.
- No instalar software, publicar, borrar, modificar el sistema o instalar en hardware sin autorización. Mantener secretos, local.properties, AVD y salidas fuera de Git. Proponer commits por incremento.
