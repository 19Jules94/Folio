# Folio Backup

Folio Backup conserva Room 1. Puede exportar páginas locales de revisión 1 o 2 y aceptar ambas revisiones al importar. La exportación normaliza la copia a revisión 2 y deja intactos los bloques originales. Las páginas importadas se escriben en revisión 2. [Formato de copia](BACKUP_FORMAT.md)

# Actualización a 0.4.0

Room conserva su versión 1 y las páginas continúan en revisión 2. El índice admite posición opcional, preferencias de pausa, suavizado, borrado y creación de páginas. Los valores ausentes reciben los predeterminados. La marca temporal de página sin cargar se excluye de la serialización. Los estilos de portadas conservan su índice y actualizan la ilustración. Se mantienen los rellenos elegidos en documentos previos. No instalar una versión más antigua sobre documentos actualizados.

# Actualización local a 0.2.1

Se mantiene Room 1 y el formato de página 2. readIndex conserva campos antiguos mediante los valores por defecto de Kotlin Serialization. Si falta historial de visitas, no se propone reanudar hasta abrir un documento. Un UUID de última página inexistente se descarta. Los nuevos colores de pluma y lápiz heredan el color anterior hasta personalizarlos. La papelera es una marca del índice y conserva los bloques hasta confirmar el borrado definitivo. Las plantillas 5–7 y las cuatro clases nuevas requieren 0.2.1 para su lectura correcta. No retroceder de versión.

## Actualización local desde 0.1.0

El esquema SQLite de Room sigue en versión 1. Se conserva la tabla Block(key, part, bytes) en folio.db y su partición de 256 KiB. No se recrean tablas. La revisión de página evoluciona con independencia de Room.

1. Archive lee el índice y reúne los bloques en orden. Las preferencias nuevas adoptan valores predeterminados cuando faltan. Los nombres de las herramientas anteriores se conservan.
2. Una página sin revision se lee con LegacyPage. Se traslada la lista lines a elementos ink conservando el identificador, la plantilla, el orden y cada muestra. El índice solo contiene metadatos de página. Los elementos proceden de cada registro independiente.
3. Al modificar la página, Archive la escribe con revision 2 y elements junto al índice en una única transacción. Otras páginas pueden seguir en revisión 1. Una lectura sin cambios no fuerza reescritura.
4. Si el UUID no coincide, la revisión no está soportada o la lectura falla, se bloquea la edición. No hay migración destructiva.

La compatibilidad es de lectura hacia delante desde 0.1.0. No instalar una compilación antigua sobre documentos ya editados con 0.2.0. La copia local de fuentes y APK anterior no contiene los cuadernos del dispositivo.

Pruebas reproducibles en MigrationTest y FlowTest.upgradeExistingDatabase. Para la prueba manual se instaló v0.1.0, se creó Atlas con tres trazos y papel punteado, se actualizó con adb install -r y se editó el documento con una figura. Véanse [antes](screenshots/v02/v010.png), [actualización](screenshots/v02/updated.png) y [reapertura](screenshots/v02/portrait.png).
