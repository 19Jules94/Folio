# ADR 002 · Persistencia local

Room 2.8.5 y KSP generan el acceso transaccional. Un índice serializado incluye metadatos, preferencias y orden. Cada página se serializa aparte. Bloques de 256 KiB limitan el tamaño de fila en CursorWindow. Se eligió Room también para las preferencias, evitando mantener otro almacén DataStore. Archivos externos necesitarían coordinar borrados y recuperación entre dos sistemas.

Un consumidor IO por proceso guarda la última instantánea inmutable completa, reutilizando páginas idénticas. Las operaciones intermedias pueden agruparse. Error de escritura visible con reintento. Error de lectura bloquea la edición para proteger los datos. Para bibliotecas grandes evaluar lectura bajo demanda y persistencia incremental por trazo.
