# Límites de Folio Backup

- Los límites de tamaño y complejidad están en [el formato de copia](BACKUP_FORMAT.md). Una biblioteca que los supere puede exportarse por cuadernos si cada uno cabe dentro de los límites.
- Si el proveedor SAF falla después de crear el documento, puede quedar un archivo incompleto en el destino. Un cierre forzoso durante la preparación puede dejar un temporal en la caché privada.
- Las preferencias, el historial de deshacer y los trazos aún en curso quedan fuera de la copia. La importación combina documentos y conserva la configuración del destino.
- Pendientes en Xiaomi Pad 6 los recorridos con almacenamiento real, páginas densas, escalas grandes y TalkBack.

# Límites de 0.4.0

- Lápiz, palma, latencia, tasa de refresco y sesiones largas en Xiaomi Pad 6 pendientes. La prioridad de la punta depende de los tipos de puntero que exponga Android. Pendientes TalkBack, escalas grandes y multiventana en hardware.
- La pausa reconoce seis clases de un trazo. Una O con pausa puede parecer un círculo. La flecha se inserta manualmente. El subrayador no dispara reconocimiento.
- La edición se limita a una hoja por gesto. Las figuras permanecen vectoriales y la goma parcial elimina figuras completas. La selección escala uniformemente. Las miniaturas pueden tardar al abrir páginas densas. La duplicación de un cuaderno resuelve todo su contenido temporalmente.
- La caché de páginas se reduce al terminar las escrituras. La cola asíncrona no protege contra el cierre forzoso durante una transacción pendiente. La navegación es directa sin inercia. No hay desenfoque continuo.
- Refine, OCR, sincronización, importación y exportación no forman parte de esta entrega.

## Histórico

# Límites de 0.2.1

- Pendiente reproducir la pausa con lápiz y dedo en Xiaomi Pad 6. El reconocimiento local admite un trazo y seis categorías. Letras geométricas e irregularidades pueden dar falsos positivos o negativos. Flecha, rombo, rectángulo redondeado y hexágono son de inserción manual.
- La Island muestra el tipo detectado y la instrucción. La previsualización se dibuja en el papel. Glass usa capas translúcidas, bordes y sombras sin desenfoque continuo.
- Pendientes rendimiento con páginas densas, rechazo de palma, escritura prolongada, pantalla dividida, TalkBack y escalas grandes. Los cierres del emulador se detallan en BUILD_LOG.md.
- La papelera es local. Borrar definitivamente elimina el contenido. Refine y servicios remotos quedan fuera de esta versión.

## Histórico

# Límites de 0.2.0

- La validación en el AVD usa entrada táctil sintética. No se conectó la Xiaomi para validar esta versión. Los datos de rendimiento del emulador son desfavorables y no permiten afirmar una tasa de fotogramas en hardware real.
- Se reconocen trazos únicos con pausa. Los umbrales pueden descartar dibujos irregulares o convertir letras geométricas. No hay reconocimiento semántico. Véase SHAPE_RECOGNITION.md.
- Escala uniforme sobre el centro de la selección. Los tiradores pueden quedar fuera de la zona visible al acercar el zoom o al seleccionar elementos cerca del borde. Las figuras se recortan al papel. El menú de selección sustituye al control flotante de zoom, y el gesto de pellizco sigue disponible.
- El lazo comprueba segmentos en el hilo de interfaz al terminar. Probar páginas muy densas antes de generalizar los resultados. El borrador usa el borde de la figura. La edición de opacidad afecta al contorno y al relleno conjuntamente.
- El historial se limita a 100 operaciones en la página activa y no sobrevive al cambio de página o recreación. La última transacción pendiente puede perderse ante un cierre abrupto. Esperar al indicador Guardado.
- No hay downgrade de documentos editados a 0.1.0. No hay exportación ni copia remota. Se conserva la carga completa en memoria y la escritura por página modificada.

---

# Límites de 0.1.0

- Sin mediciones de presión, palma, precisión o latencia en Smart Pen. Se ignoran dedos durante un trazo con lápiz y se atienden cancelaciones del sistema. El rechazo previo al contacto depende del dispositivo. No se asignan botones propietarios.
- El historial de 100 operaciones se reinicia al cambiar de página, recrear la actividad o salir. Las páginas y trazos se conservan. Se restablece el ajuste al ancho al cambiar de tamaño.
- Una muerte del proceso antes del commit puede descartar cambios pendientes. El trazo en curso no se persiste. No existe exportación, sincronización ni copia en nube. No desinstalar para actualizar.
- Se cargan todas las páginas en memoria y se reserializa la página modificada. La detección del borrador es lineal en las muestras y aproxima la curva por segmentos. Las miniaturas usan caché de dibujo mientras están visibles. Pendientes perfiles de bibliotecas extensas.
- Grosor por herramienta, color compartido por los instrumentos de tinta y color propio del subrayador. El lápiz usa transparencia y presión sin textura granular. Los controles de color indican su posición a TalkBack. Falta validar accesibilidad completa y ventanas muy estrechas.
- Solo compilación debug local. Pruebas virtuales en Android 16. Sin ejecución en macOS, GitHub Actions, API mínima ni hardware Xiaomi.
