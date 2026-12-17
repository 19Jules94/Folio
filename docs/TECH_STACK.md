# Matriz de compatibilidad · 17 diciembre 2026

0.2.0 conserva todas las dependencias y el wrapper de 0.1.0. Reconocimiento y transformaciones son Kotlin puro. Se utiliza RenderNode desde API 29 en Canvas acelerado y Picture en los demás casos. No se integra OpenCV ni se requieren bibliotecas externas de reconocimiento.

Versiones estables observadas en los metadatos oficiales de [Google Maven](https://maven.google.com/), [Maven Central](https://repo.maven.apache.org/maven2/), [SDK](https://dl.google.com/android/repository/repository2-3.xml) y [Gradle](https://services.gradle.org/versions/current). Se excluyen previews. [Enlaces y referencias de diseño](TECHNOLOGY_SOURCES.md).

| Tecnología | Estable observada | Selección | Motivo y verificación |
|---|---|---|---|
| Android Studio | Rabbit 3 2026.2.3 | AI-262.10968.63.2623.17128235 | IDE instalado y JBR incluido |
| Android, SDK | 17 QPR2, 37.2 | compile 37.2, target 37, min 26 | Compose exige 37.1 o superior. API mínima independiente para Android 8+. Pad 6 pendiente de conexión |
| Build Tools | 37.0.0 | 37.0.0 instalado | aapt y apksigner verificados |
| AGP | 9.5.3 | 9.5.3 | Kotlin integrado, DSL de versión menor |
| Gradle | 9.9.4 | 9.8.1 | Distribución local compatible con AGP y Java 25. Wrapper oficial generado por Gradle |
| JDK y toolchain | [27](https://jdk.java.net/27/) | JBR 25.0.4.1 | Toolchain del proceso Gradle, sin descarga automática de otro JDK. Java source/target y Kotlin jvmTarget 17 |
| Kotlin y plugins Compose Compiler y Serialization | 2.5.0 | 2.4.21 | Rama 2.4 documentada para D8. buildEnvironment confirma KGP 2.4.21 sobre 2.2.10 del POM de AGP. [Compiler](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler) alineado |
| Compose BOM y UI | 2026.12.00 y 1.13.1 | iguales | Resuelve Material3 1.5.0, tooling y test JUnit4 |
| Activity Compose | 1.13.0 | 1.13.0 | Activity única y back |
| Lifecycle ViewModel Compose | 2.11.1 | 2.11.1 | Estado y creación por fábrica |
| Navigation Compose | 2.10.2 | omitida | Tres destinos, BackHandler y estado restaurable |
| AndroidX Ink | 1.0.0 | omitida | Véase ADR 001. No condiciona minSdk. El manifiesto de [ink-authoring-android](https://dl.google.com/dl/android/maven2/androidx/ink/ink-authoring-android/1.0.0/ink-authoring-android-1.0.0.aar) declara mínimo 23, compatible con 26 |
| KSP | 2.3.16 | 2.3.16 | Procesamiento Kotlin completado para Room |
| [Room](https://developer.android.com/jetpack/androidx/releases/room) | 2.8.5 | 2.8.5 | Compilador y runtime alineados, transacciones verificadas |
| DataStore | 1.3.0 | omitida | Preferencias en el índice Room |
| Coroutines Android | 1.11.0 | 1.11.0 | StateFlow y consumidor IO |
| Serialization JSON | 1.13.0 | 1.12.0 | Línea conservadora con Kotlin 2.4, roundtrip probado |
| JUnit 4 | 4.13.2 | 4.13.2 | JVM y Compose |
| AndroidX Test Runner y ext JUnit | 1.7.0 y 1.3.0 | iguales | Pruebas reales en API 36.1 |

La combinación seleccionada se comprobó compilando, ejecutando y consultando debugRuntimeClasspath. No se ensayaron todas las combinaciones posibles ni se presume que las versiones posteriores sean incompatibles.


