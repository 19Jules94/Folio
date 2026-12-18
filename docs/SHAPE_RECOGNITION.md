# Reconocimiento local

Recognition.kt usa Kotlin puro. No hay dependencias de visión artificial, red ni modelos. Se evaluaron la [simplificación Douglas–Peucker y el ajuste de contornos](https://docs.opencv.org/4.13.0/dd/d49/tutorial_py_contour_features.html). Se usan simplificación y ajuste por ejes principales con verificación de error.

1. Desde 0.4.0, tras movimiento superior a 6 dp se reinicia una pausa de 520 ms por defecto. Se excluyen borrador, subrayador, lazo y creación manual. El análisis se ejecuta en Dispatchers.Default y se descartan resultados obsoletos.
2. Se requieren dos muestras para rectas, cuatro para contornos y 28 unidades de recorrido. Se remuestrea por longitud en 97 posiciones. El umbral mínimo se expresa en papel y los errores se normalizan respecto al tamaño. La estabilidad de la pausa se mide en pantalla.
3. Recta si cuerda/recorrido supera 0,96 y el desvío máximo es inferior al 4,5 % del recorrido.
4. Para contornos, diagonal mínima 22, cierre hasta el 19 % de la diagonal y recorrido entre 1,8 y 3,55 diagonales. Se rota la secuencia para empezar lejos del centro y se simplifica con tolerancia 4,2 % de la diagonal.
5. Con tres vértices se reconstruye el triángulo sobre su lado mayor. Con cuatro se comprueba ortogonalidad aproximada, coseno absoluto hasta 0,29, y se promedian lados opuestos. Con 5 a 14 se calculan ejes por covarianza y extremos en el sistema girado. Se rechazan errores radiales medios superiores a 0,068 o máximos superiores a 0,195. Relación menor/mayor superior a 0,91 regulariza a cuadrado o círculo.
6. Se exige proporción de longitud frente al perímetro entre 0,87 y 1,15. Error medio de distancia al contorno hasta 0,032 y máximo 0,085 de la diagonal. Confianza heurística mínima 0,72, calculada como 1 menos seis veces el error medio, 1,1 veces el máximo y 0,32 veces el cierre relativo. No es una probabilidad calibrada.

La detección es conservadora en trazos cortos, óvalos muy alargados y contornos incompletos. Letras como O dibujadas con pausa pueden confundirse con figuras. Las pruebas sintéticas no sustituyen escritura real. No se incluyen flechas ni rombos específicos.
