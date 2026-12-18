# Folio Backup · formato 1

`.folio` contiene un cuaderno editable y su carpeta, si tiene una. `.foliobackup` contiene las carpetas y los cuadernos activos y en papelera de la biblioteca. Ambas extensiones usan un ZIP de un solo disco en ZIP32, sin comentario de archivo ni directorios explícitos. Las entradas usan rutas canónicas y JSON UTF-8. El manifiesto puede ir en cualquier posición.

| Entrada | Contenido |
|---|---|
| `manifest.json` | `formatVersion` (entero, 1), `kind` (`book` o `library`), `appVersion`, `createdAt` (ISO 8601 UTC con `Z`) y `entries` (lista de objetos con `path`, `size` en bytes y `sha256` hexadecimal en minúsculas). La lista cubre todas las entradas salvo el propio manifiesto. |
| `library.json` | Solo en una copia completa. `folders` es la lista ordenada de objetos `Folder` y `books` la lista ordenada de UUID de cuaderno. |
| `books/<uuid>/book.json` | Objeto con `book` (metadatos serializados de `Book`, con las páginas en orden y sus `elements` vacíos) y `folder` (objeto `Folder` del cuaderno individual, o `null`). Los metadatos de página del índice usan revisión 2. |
| `books/<uuid>/pages/<uuid>.json` | Objeto de página completo. La exportación escribe revisión 2 (`elements`, discriminadores `ink` y `shape`). La importación admite también revisión 1 (`lines`, revisión explícita o ausente). |

Los UUID de carpeta, cuaderno y página son canónicos en minúsculas y únicos en su ámbito. Los elementos son únicos dentro de la página a la que pertenecen. El índice determina el orden de cuadernos, carpetas y páginas. El orden de los elementos conserva la profundidad. Se guardan fechas, favoritos, papelera, portada, formato, orientación, plantilla, última página y posición de lectura, además de la geometría y los estilos completos de tinta y figuras. Las preferencias de la instalación, las cachés y el historial de deshacer quedan fuera de la copia.

## Exportación e importación

Se prepara un ZIP en caché privada cuando las escrituras pendientes ya están confirmadas. La cola de persistencia conserva el mismo índice y las mismas páginas en disco durante la captura, mientras admite nuevas ediciones en memoria. Folio valida el ZIP antes de abrir el selector de destino. El éxito de la exportación se muestra después de cerrar la salida del proveedor de documentos. Si esa escritura falla, el destino puede quedar incompleto.

La importación copia el archivo seleccionado a caché privada con límite de bytes. Comprueba directorio central y entradas locales, rutas, tamaños, CRC, SHA-256, JSON, revisiones, identificadores, referencias y geometría. Los datos se leen como flujos y nunca se extraen a rutas del archivo. Los hashes detectan corrupción y carecen de autenticación. La confirmación indica el alcance y las cantidades antes de intervenir en la biblioteca.

La aplicación de una copia combina los documentos en una transacción Room e inserta las páginas nuevas y el índice actualizado. Los objetos que llegan se añaden en su orden original. Una carpeta con el mismo UUID y nombre se reutiliza. Una carpeta con el mismo UUID y otro nombre, un cuaderno con UUID repetido o una página cuyo UUID ya está en la biblioteca requieren confirmar **Importar como copia**. Folio asigna nuevos UUID a los registros en conflicto y actualiza las referencias de carpeta, última página y posición de lectura. Los UUID de los elementos se conservan dentro de cada página. Los cuadernos en papelera conservan esa condición. Las preferencias del destino se conservan.

Ambos selectores SAF solicitan archivos locales con `EXTRA_LOCAL_ONLY`. El borrador privado de exportación se elimina al cancelar el selector o al terminar de copiar. El temporal de lectura se elimina tras validar. Se puede cancelar la preparación, la lectura o la confirmación. Una transacción o una copia al destino ya iniciada termina antes de mostrar su resultado. [Storage Access Framework](https://developer.android.com/training/data-storage/shared/documents-files) · [Intents comunes de Android](https://developer.android.com/guide/components/intents-common#OpenFile)

## Límites

| Recurso | Máximo |
|---|---:|
| ZIP comprimido | 26 MiB |
| Entradas | 4096 |
| Directorio central, manifiesto y cada entrada de metadatos | 1 MiB cada uno |
| Datos declarados, excluido el manifiesto | 24 MiB |
| Entrada de datos de una página | 6 MiB |
| Elementos y muestras en toda la copia | 30 000 y 200 000 |
| Profundidad y complejidad estructural por JSON | 16 niveles y 650 000 separadores o aperturas estructurales |

Las longitudes, coordenadas y otros valores geométricos deben ser finitos y estar dentro de los límites de validación. Se admiten coordenadas fuera del papel y presión mayor que 1 cuando el dispositivo la entrega. Los límites de archivo, geometría y estructura acotan la memoria y el trabajo incluso con entradas muy comprimidas. Si un archivo supera alguno, se cancela la operación con un mensaje localizado. Los casos reproducibles están en [BackupTest](../app/src/test/java/dev/folio/BackupTest.kt) y [BackupStoreTest](../app/src/androidTest/java/dev/folio/BackupStoreTest.kt).
