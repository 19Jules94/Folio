# Folio Design System · 0.2.1

Design.kt define escala de 4–40 dp, radios de 9, 13, 18 y 26 dp y cápsulas completas. Display 38 sp, título 32, sección 18, cuerpo 16, etiquetas 14–15 y metadatos 13. Sans del sistema y serif en portadas. Los vectores se dibujan en Folio.

El fondo claro #F5F5F7 y el lienzo #F0F0F4 enmarcan el papel. El tema oscuro usa #111113 y #18181C, con superficies #202024. El azul de marca #007AFF se oscurece para texto sobre claro y se aclara sobre oscuro. El documento conserva papel y tinta. Folio Glass combina opacidad alta, contorno fino y elevación de 7 dp, sin filtros de desenfoque sobre el lienzo.

El Dock flota abajo o arriba según Ajustes. Se desplaza horizontalmente en ventanas estrechas. Tocar el instrumento activo abre grosor, opacidad y colores en la Island. Los números de grosor están expresados en unidades del documento. Los colores recientes se complementan con hasta cuatro favoritos. La muestra activa abre el color personalizado. El selector de formas y los menús se anclan con AnchorPosition y se cierran al tocar fuera.

La Island prioriza error, detección, herramienta, aviso de conversión fallida, selección y finalmente guardado. Se oculta en reposo. El progreso aparece tras 400 ms de espera y la confirmación solo tras completar la transacción más reciente. La cola reintenta automáticamente y permite adelantar el reintento. Los efectos de Compose cancelan las transiciones al salir. En pantallas estrechas la cápsula baja para no tapar la cabecera.

Workspace mantiene su panel lateral desde 740 dp. El editor usa tira horizontal de páginas por debajo de 700 dp. Portadas y miniaturas se dibujan desde datos del documento. Las muestras del selector amplían un fragmento del papel para hacer visible el patrón. Las seis referencias se interpretan mediante controles reales. Refine y el contenido manuscrito de las referencias no se simulan.
