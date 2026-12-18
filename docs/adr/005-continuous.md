# 005 · Navegación continua y preservación de la tinta

Se conserva una sola InkView. Cada página usa coordenadas locales. PageStrip calcula el intervalo visible a partir de altura, escala y separación de 14 dp. Al cambiar la hoja activa se traslada el origen y se conserva la posición del contenido en pantalla. El zoom opera sobre el punto focal. El índice guarda UUID, aumento relativo, centro horizontal y borde superior en unidades de papel.

La página activa usa Picture y RenderNode donde esté disponible. La caché adyacente conserva hasta seis Pictures. La biblioteca lee el índice al arrancar. Se resuelve la página activa y hasta cuatro a cada lado en IO. Las páginas pendientes de carga no admiten edición. Las miniaturas solicitan sus propios datos bajo demanda. Una página fría es una referencia temporal, nunca sustituye su contenido en Room. Solo se expulsan páginas guardadas. Se conservan hasta ocho historiales por sesión con cien operaciones cada uno.

InkView sigue el puntero por ID y procesa el historial de MotionEvent. La punta tiene prioridad. Un segundo dedo cancela la edición táctil provisional. Los cambios de distancia entre dedos inhiben la creación de páginas. El exceso de desplazamiento al final se confirma al soltar. Cancelar descarta el gesto. La última muestra de levantamiento no invalida una propuesta visible.

La cola conflada guarda cambios en cuanto puede y conserva el último estado pendiente mientras hay otra transacción activa. El escritor sobrevive a la actividad. onStop adelanta el reintento tras un error. No hay confirmación de éxito en pantalla. Una interrupción del proceso antes del commit puede perder cambios pendientes.
