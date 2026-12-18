# 006 · Copia lógica local

Se usa el ZIP versionado de [Folio Backup](../BACKUP_FORMAT.md). En un cuaderno individual, `book.json` incorpora la carpeta para conservar su referencia y nombre aunque el destino esté vacío. En una copia completa, el índice de intercambio lleva el orden y las carpetas, y la configuración sigue siendo propia de cada instalación.

Store comparte un mutex de disco entre el escritor y las copias. La exportación toma el índice tras confirmar la revisión pendiente y lee las páginas bajo esa barrera. Las escrituras que llegan durante la captura se guardan al salir. El archivo temporal se valida fuera de la barrera y el destino se pide al usuario al terminar la preparación.

La importación comprueba los conflictos de nuevo al adquirir la barrera. Durante la aplicación, Store aplaza las ediciones entrantes y las aplica después del éxito o del rollback. La transacción comprueba que las claves de las páginas nuevas estén libres, inserta sus bloques y reemplaza el índice. Store publica los metadatos importados tras el commit y carga las páginas bajo demanda. Esto conserva la tabla Block y evita que una escritura pendiente sustituya el índice recién importado.
