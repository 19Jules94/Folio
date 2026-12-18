# Documento vectorial · revisión 2

Book conserva el UUID, fechas, carpeta, formato y orientación. Page contiene una lista ordenada de Element. En Kotlin conserva el nombre interno lines para limitar el cambio de llamadas. En JSON se llama elements. La página propietaria da el identificador de página y la posición en la lista da la profundidad visual, del fondo al frente.

| Tipo estable | Datos |
|---|---|
| ink · Line | UUID, herramienta, ARGB, grosor, alfa, puntos x/y, presión efectiva, tiempo e inclinación |
| shape · Figure | UUID, clase, centro, ancho w, alto h, ángulo en radianes, contorno, grosor, alfa, relleno opcional y posición relativa del ápice |

El papel tiene dimensiones fijas por formato en unidades de documento. El zoom de pantalla no forma parte del modelo. Los trazos transformados guardan puntos resultantes, sin alterar presión ni tiempo. Las figuras guardan dimensiones y ángulo, sin almacenar una segunda copia del contorno. El segmento usa centro, longitud y ángulo. En un triángulo apex sitúa la punta sobre la base normalizada.

El renderizador común conserva curvas exactas para óvalos. El hit test aproxima estas curvas por 96 segmentos. Al duplicar una página se renuevan los UUID de todos sus elementos. Añadir un tipo futuro exigirá su discriminador estable, serialización, geometría, dibujo y pruebas de compatibilidad.

La copia de seguridad guarda los metadatos del cuaderno y las páginas por separado con los mismos valores y discriminadores. Si cambia un UUID de página al importar, se actualizan las referencias de lectura y se conservan los UUID de los elementos en su propia página. [Formato de copia](BACKUP_FORMAT.md)
