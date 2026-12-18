# Smart Shapes · 0.4.0

La incidencia de Xiaomi se investigó sobre el flujo MotionEvent de InkView. Compose aloja la vista Android sin otro detector de escritura. El puntero se sigue por ID, incluidos históricos. La presión afecta al estilo y la pausa se mide por posición. Un segundo dedo cancela la edición táctil y activa navegación. Una punta activa ignora otros contactos hasta soltar o cancelar.

El temporizador anterior ya era independiente de ACTION_MOVE. Sin embargo, si al alcanzar cuatro muestras el movimiento no salía del radio previo, podía no armarse. Una larga cola de temblor también podía inflar el recorrido. Se corrigieron ambos casos sin atribuirles todavía la incidencia física.

Hold inicia el temporizador con el primer movimiento significativo y lo reinicia al alejarse más de 6 dp del ancla, convertidos según densidad y zoom. Tras 520 ms por defecto (450–650 ms en Ajustes) se analiza en Default una copia hasta el ancla estable. Se omiten desplazamientos inferiores al 0,8 % de la dimensión mayor. La tinta original permanece intacta. Reanudar el dibujo, cancelar, perder foco, cambiar herramienta o página y desmontar la vista invalidan propuestas obsoletas. Al soltar se confirma la figura visible. ACTION_UP ya no reinicia la pausa aunque la coordenada de salida se desvíe. Una pequeña vuelta adicional al cerrar el contorno se recorta únicamente para el análisis. Deshacer recupera la tinta.

Con el lazo y un solo trazo seleccionado, el icono de encuadre junto a la selección ejecuta **Convertir en forma**. Conserva identidad, posición en la pila y estilo. Si no se alcanza la confianza mínima se muestra un aviso y se mantiene el original. Se puede usar con reconocimiento automático desactivado.

El detector reconoce seis clases. Flecha, rombo, rectángulo redondeado y hexágono son de inserción manual. Ver [ajuste y umbrales](SHAPE_RECOGNITION.md) y [pruebas](TESTING.md).
