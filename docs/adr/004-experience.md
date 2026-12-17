# 004 · Interacción y persistencia en 0.2.1

Se mantiene la entrada MotionEvent en InkView. Hold mide la pausa sin depender de nuevas muestras y el análisis se hace sobre una copia en Dispatchers.Default. Invalidar la generación al cancelar evita aplicar una propuesta tardía. El historial conserva la tinta original.

Compose presenta el estado de guardado y edición en Island. El Dock comparte herramientas y estilos con el editor. Glass evita el coste de desenfocar el lienzo durante la escritura.

La papelera y la última página son metadatos del índice con valores por defecto para cuadernos antiguos. Se conserva el esquema Room y el formato de las páginas. No se garantiza que una aplicación anterior interprete figuras nuevas.
