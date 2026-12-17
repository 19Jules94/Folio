# Desarrollo

Android Studio Rabbit 3 con JBR 25. Indica el SDK local desde el IDE o ANDROID_HOME para la sesión. Usa la plataforma 37.2 y Build Tools 37.0.0. No se necesita Gradle global. El wrapper fija 9.8.1. Selecciona el JBR en Gradle JDK y JAVA_HOME de la sesión.

Windows PowerShell

```powershell
.\gradlew.bat --version
.\gradlew.bat projects
.\gradlew.bat assembleDebug
.\gradlew.bat test
.\gradlew.bat lint
```

macOS Apple Silicon

```sh
chmod +x gradlew
./gradlew --version
./gradlew projects
./gradlew assembleDebug test lint
```

Usar una imagen ARM64 en Apple Silicon y x86_64 con WHPX en Windows. Las pruebas instrumentadas se describen en TESTING.md. CI usa Linux con Java 25. macOS y CI pendientes de ejecución.
