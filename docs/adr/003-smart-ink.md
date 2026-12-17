# ADR 003 · Elementos editables y Smart Ink

Aceptada el 17 de diciembre de 2026. El tipo sellado Element distingue tinta y figura. La geometría derivada evita sincronizar cajas persistidas. El orden de la lista sustituye un z-index redundante. Se conserva el modelo vectorial previo y se migra el JSON al editar cada página.

El historial registra las diferencias por índice antes y después, con un máximo de 100 operaciones activas. La conversión registra el trazo y su sustitución para que el primer deshacer muestre el original. Solo se encola el resultado final. Una transformación no modifica el documento durante el movimiento.

Se mantienen View, Compose y Room. La detección local evita descargar bibliotecas y permite probar geometría sin Android. La caché de geometría se invalida por identidad de objeto, ya que el UUID persiste durante los cambios de estilo y posición.
