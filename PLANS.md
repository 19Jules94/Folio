# Plan vigente — evolución desde 0.4.0

Este plan registra el incremento de Folio Backup y los objetivos siguientes. Mantener la validación física pendiente de 0.4.0, incluidos Smart Pen, palma, latencia, páginas densas y accesibilidad. Conservar la instalación que contiene los datos reales.

## 0.5.0 — Folio Backup
1. Auditar persistencia, cola de escrituras, formatos y pruebas existentes.
2. Implementar exportación individual y completa mediante formato versionado (docs/BACKUP_FORMAT.md).
3. Implementar validación e importación transaccional sin sobrescritura silenciosa.
4. Integrar selección de archivos y acciones en biblioteca/ajustes existentes.
5. Probar ida y vuelta, datos antiguos, conflictos, archivos dañados, fallos de escritura y recuperación en entorno aislado. Actualizar documentación y versión solo tras validar.

Formato 1, snapshot e importación transaccional implementados y verificados en FolioTablet. Queda pendiente el recorrido físico de copia y recuperación en Xiaomi Pad 6. [Resultados](docs/BUILD_LOG.md) · [Formato y límites](docs/BACKUP_FORMAT.md)

## 0.5.1 — Visual Refinement
Refinar componentes existentes, biblioteca, ajustes y editor; corregir navegación duplicada. Conservar motor, accesibilidad y temas. Aprobar referencias visuales antes de implementar.

## 0.6.0 — Folio Studio
Evaluar texto editable, fuentes personalizadas, código y fórmulas. Extender el modelo con discriminadores estables y pruebas de compatibilidad.

## 0.7.0 — Folio Intelligence
Evaluar OCR local, proveedores opcionales, contexto selectivo, caché, límites y métricas de consumo. Definir estrategia y privacidad antes de introducir red.

## 0.8.0 — Folio Memory
Evaluar RAG, búsqueda semántica y herramientas de estudio. No implementar anticipadamente.

---

# Registro histórico (conservado)

# 0.4.0 · Craft & Ink

Revisión de diseño, motor y navegación continua. Próximo paso en Xiaomi Pad 6 con los casos de docs/TESTING.md. Revisar latencia en páginas densas y ajustar umbrales con ejemplos reales antes de ampliar el reconocimiento.

# 0.2.1 · Design & Experience

Implementados y probados en FolioTablet el temporizador de pausa, la conversión manual, Island y Dock, Workspace, papelera recuperable, creación con vista previa y ajustes. Véanse docs/TESTING.md y docs/BUILD_LOG.md.

Prioridad siguiente. Reproducir la incidencia en Xiaomi Pad 6 con lápiz y dedo antes de cambiar umbrales. Medir latencia en páginas densas y revisar accesibilidad en ventanas estrechas.

# 0.2.0 · Smart Ink

0. Auditoría completada. 12 pruebas JVM y 2 instrumentadas correctas, lint sin errores. Copia local en .recovery-v010. Rama propuesta feature/smart-ink.
1. Completado. Modelo y migración. Conservar IDs y puntos al abrir v1.
2. Completado. Lazo y transformaciones. Un paso de historial por gesto.
3. Completado. Seis figuras y conversión reversible con pausa.
4. Completado. Rediseño de editor, controles de zoom y estados de persistencia.
5. Validado en AVD. Actualización in situ, capturas, 32 pruebas JVM y 5 instrumentadas, lint sin errores y APK firmado. Las pruebas físicas siguen abiertas.

Próximos pasos para 0.2.0

- Validar Smart Pen en Xiaomi Pad 6 con trazos reales, documentos densos, gestos y palma. Medir tiempos de fotograma y latencia antes de ajustar umbrales.
- Verificar la instalación sobre la copia concreta del usuario con su firma, preservando los datos. No desinstalar.
- Ampliar el corpus con figuras y escritura reales antes de evaluar nuevas clases.

Commits sugeridos por incremento en feature/smart-ink

1. feat: migrar páginas a elementos vectoriales
2. feat: añadir lazo e historial de transformaciones
3. feat: reconocer y editar seis figuras locales
4. feat: renovar instrumentos, zoom y páginas
5. test: cubrir actualización, interacción y recuperación

El estado de 0.1.0 que sigue es histórico.

# Estado 0.1.0 · 17 diciembre 2026

| Incremento y commit propuesto | Criterio y estado |
|---|---|
| 0 · build: configurar Android y wrapper | Hecho. Studio, SDK, projects y APK debug |
| 1 · feat: identidad y sistema visual | Hecho. Icono, recursos, temas y previews. Capturas revisadas |
| 2 · feat: biblioteca local y creación | Hecho. Crear carpeta y cuaderno abre editor. Verificado en AVD |
| 3 · feat: escritura vectorial y herramientas | Implementado. Trazo con dedo, color, pluma y borrador probados. Falta Smart Pen |
| 4 · feat: historial, páginas y persistencia | Hecho. Navegar, deshacer y recuperar al reabrir probados |
| 5 · test: validar APK y documentar entrega | Debug firmado y verificado, 12 unitarias y 2 instrumentadas. Validación física abierta |

Pendientes por orden de prioridad

1. Instalar con autorización en Pad 6 y completar docs/TESTING.md. Aceptar cuando presión, precisión y rechazo de palma funcionen en escritura real y existan medidas de latencia.
2. Medir el coste de cargar y editar páginas densas. Verificar recuperación interrumpiendo el proceso y documentar la última transacción recuperada.
3. Revisar TalkBack, fuente grande, español, multiventana, API mínima y macOS. Ejecutar CI cuando exista repositorio remoto autorizado.

No se han creado commits ni publicado código.
