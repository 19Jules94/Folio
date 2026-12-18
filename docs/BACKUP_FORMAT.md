# Folio Backup — especificación propuesta v1

Estado: diseño pendiente de implementación y contraste con el código. No modifica por sí mismo el esquema Room.

## Alcance
- `.folio`: un cuaderno editable, incluidas todas sus páginas y elementos.
- `.foliobackup`: biblioteca completa, carpetas, cuadernos activos y papelera recuperable, orden y metadatos necesarios. Preferencias locales no sensibles solo si son compatibles y se documentan.
- Sin PDF, sincronización, OCR, IA ni exportación de secretos en esta fase.

## Contenedor
ZIP con manifest.json UTF-8 y payload lógico versionado. Propuesta de entradas: `manifest.json`, `library.json` (solo biblioteca completa), `books/<uuid>/book.json`, `books/<uuid>/pages/<uuid>.json`. Usar serializadores existentes o adaptadores compatibles; no copiar SQLite en caliente. El manifiesto declara formatVersion=1, kind (book/library), appVersion, createdAt UTC y lista de entradas de datos con tamaño y SHA-256. Los hashes detectan corrupción, no autentican al autor. Documentar esquema exacto y fixtures antes de consolidarlo.

## Fidelidad
Preservar UUID, fechas, carpeta, formato, orientación, plantilla, portada, orden, última página y elementos ink/shape con sus datos completos; preservar papelera en copia completa. Mantener coordenadas, presión, tiempo, inclinación, estilo, profundidad y geometría. Confirmar campos reales en el código. No exportar cachés, secretos ni historial transitorio. Restaurar zoom/posición si están persistidos y son compatibles.

## Exportación
Usar Storage Access Framework y URI seleccionada por el usuario, sin permisos generales de almacenamiento. Esperar confirmación de persistencia y obtener snapshot consistente mediante el mecanismo de serialización/transacción existente. Preparar y validar archivo temporal privado antes de copiar al destino; informar éxito solo tras cerrar la salida correctamente. Si falla la copia, informar que el destino puede estar incompleto; limpiar temporales propios. IO fuera del hilo UI. No cambiar datos originales.

## Importación
Leer a staging privado; validar antes de mutar datos: versión, tipo, entradas únicas, rutas seguras, tamaños, hashes, JSON, UUID, referencias, discriminadores y valores geométricos válidos. Rechazar rutas absolutas, traversal, entradas inesperadas, duplicadas y archivos truncados. Limitar tamaño comprimido/descomprimido, entradas y memoria; justificar límites con pruebas. No extraer rutas no confiables directamente al sistema de archivos. Rechazar versiones futuras no soportadas sin modificar datos.

Importar sin sobrescribir ni borrar datos existentes. En conflictos, ofrecer cancelar o importar como copia con remapeo coherente de UUID y referencias; preservar identificadores sin conflicto. La importación completa combina bibliotecas, no sustituye la actual. Resolver carpetas y preferencias sin sobrescritura silenciosa. Confirmar alcance antes de aplicar. Aplicar en una transacción Room o mecanismo equivalente con rollback verificable y coordinación con Store/cola IO; refrescar estado tras commit. No anunciar éxito antes de persistir. Restauración exacta se verifica sobre una biblioteca vacía aislada.

## UI
Acción Exportar en menú del cuaderno; Exportar biblioteca e Importar en ajustes o biblioteca existente. Progreso, cancelación segura, errores localizados y resumen de importación. No rediseñar pantallas.

## Criterios de aceptación
- Ida y vuelta de cuaderno con tinta, figuras, estilos y múltiples páginas; comparar modelo lógico completo.
- Copia completa con carpetas, papelera, orden y metadatos; restauración aislada.
- Compatibilidad con páginas v1/v2 y actualización in situ con misma firma.
- Conflictos, cancelación, archivo corrupto, versión futura, rutas maliciosas, límites y fallo de IO/rollback sin pérdida de datos previos.
- Exportación mientras hay escrituras pendientes y páginas densas; verificar snapshot consistente.
- Pruebas JVM y de integración/instrumentadas pertinentes. Nunca desinstalar la tablet real para probar; usar instalación aislada autorizada.
