# Smart Ink · guía de uso

En Ajustes → Smart Ink activa el reconocimiento. Con bolígrafo, pluma o lápiz, termina la figura y mantén la punta quieta unos 520 ms. Levanta al ver la previsualización. Continuar el trazo cancela la propuesta. Deshacer recupera la tinta original.

Para insertar directamente elige Formas, selecciona una clase y arrastra. Tras soltar, Folio pasa al lazo con la figura seleccionada. La creación manual funciona con Smart Ink desactivado.

## Selección

Rodea los elementos o toca uno con el lazo. Arrastra el interior para mover, una esquina para escalar proporcionalmente desde el centro o el control superior para girar. El menú superior de la Island cambia contorno, grosor y opacidad, ofrece relleno cuando corresponde, duplica, trae al frente, elimina o deselecciona. Tocar fuera también deselecciona.

Se cierra el lazo uniendo el extremo con el inicio. La caja descarta candidatos alejados. Se acepta el primer punto interior o un cruce de segmentos, incluidos contactos colineales. Un lazo interior al relleno también lo selecciona. Un toque prioriza el elemento superior e incluye el interior de figuras cerradas sin relleno. La tinta usa la línea central de las muestras. La selección no se guarda.

El algoritmo de paridad se basa en [PNPOLY de Franklin](https://wrfranklin.org/Research/Short_Notes/pnpoly.html). Los [cruces de segmentos](https://gh.cp-algorithms.com/main/geometry/check-segments-intersection.html) usan productos cruzados y proyecciones. Los gestos se previsualizan con [transformaciones de Canvas](https://developer.android.com/reference/android/graphics/Matrix) y se aplican una sola vez al levantar la punta.

## Navegación

Con escritura táctil desactivada, un dedo navega y el lápiz edita. Con ella activada, dos dedos navegan y amplían. El segundo dedo cancela una edición táctil provisional. La punta activa tiene prioridad frente a nuevos dedos. El porcentaje expresa la escala relativa al ancho útil. Pulsarlo vuelve al 100 %. El botón lateral ajusta la página completa. Ajustar al ancho en el menú recentra. El modo concentración se cierra con el icono de la esquina superior derecha.
