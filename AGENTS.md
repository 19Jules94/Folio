# Trabajo en Folio

## Reglas permanentes
- Kotlin, Compose, catálogo y wrapper existentes. Mantener un módulo, dominio sin Android y coordenadas del papel. Reutilizar componentes; no refactorizar fuera del encargo.
- Priorizar escritura, calidad visual, estabilidad y recuperación local en Xiaomi Pad 6. Mantener dev.folio y compatibilidad con páginas v1/v2. No renombrar discriminadores JSON ni usar migraciones destructivas. Preservar UUID, orden, papelera hasta confirmación expresa y última página por UUID.
- Mantener seis figuras reconocibles y cuatro exclusivamente manuales. No modificar umbrales sin evidencia.
- Localizar textos en español e inglés; considerar tema oscuro, ventanas compactas, ambas orientaciones, TalkBack y escalado.
- Offline por defecto. No introducir red, ML, PDF, analítica, servicios externos ni funciones futuras salvo encargo explícito. No guardar secretos en Git.
- No instalar software, publicar, borrar datos, modificar el sistema ni instalar en hardware sin autorización. Actualizar con adb install -r y mismo certificado. No ejecutar tareas que desinstalen en dispositivos de continuidad; usar am instrument directamente en emuladores autorizados.

## Contexto selectivo
Leer el encargo y la sección vigente de PLANS.md. Consultar solo documentación pertinente; ampliar si aparecen dependencias o riesgos.

| Área | Documentación en docs/ |
|---|---|
| Diseño | DESIGN_SYSTEM.md |
| Editor y reconocimiento | SMART_INK.md, SMART_SHAPES.md, SHAPE_RECOGNITION.md, DOCUMENT_MODEL.md |
| Persistencia y backup | ARCHITECTURE.md, DOCUMENT_MODEL.md, DATA_MIGRATION.md, BACKUP_FORMAT.md |
| Pruebas y entrega | TESTING.md, KNOWN_LIMITATIONS.md, BUILD_LOG.md (entradas relevantes) |
| IA (cuando se autorice) | ARCHITECTURE.md y AI_STRATEGY.md si existe |

## Ejecución
- Inspeccionar código y pruebas afectados antes de editar. Verificar versiones estables en fuentes oficiales si se necesitan cambios de dependencias.
- Mantener cambios pequeños; no recorrer ni volcar todo el repositorio sin motivo. No repetir lecturas o compilaciones sin necesidad.
- Ejecutar pruebas específicas durante el desarrollo; antes de entregar ejecutar assembleDebug, test, lint y pruebas instrumentadas pertinentes en emuladores autorizados. No confundir resultados virtuales y físicos. Informar bloqueos y pruebas no realizadas.
- Documentar decisiones relevantes en docs/adr, actualizar PLANS, BUILD_LOG, KNOWN_LIMITATIONS y, cuando corresponda, README y CHANGELOG. No declarar versiones o pruebas como completadas sin evidencia.
- Respuesta final breve: cambios, pruebas, riesgos pendientes y commit sugerido. No hacer commit ni push salvo autorización.
