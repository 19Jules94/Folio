# Instalación en Xiaomi Pad 6

APK de desarrollo firmado con clave debug local en `app/build/outputs/apk/debug/app-debug.apk`. Requiere Android 8 o posterior. Las actualizaciones requieren el mismo applicationId y certificado. Desinstalar elimina los datos locales.

## Actualización 0.2.1 → 0.4.0

Espera a que termine el guardado y cierra el editor anterior. Mantén instalada la aplicación. La nueva compilación conserva dev.folio y aumenta el código de 3 a 4. En la instalación manual elige Actualizar. Mediante ADB utiliza install -r. Si Android indica firma incompatible, detente y localiza la clave usada para firmar el APK instalado. No desinstales ni borres datos. Después abre un cuaderno antiguo, verifica los trazos y comprueba la reapertura. El guardado normal es silencioso. Si hay un error, reintenta antes de salir.

## Transferencia manual

Copia el APK por USB a Descargas. Ábrelo en el gestor de archivos. Si Android lo solicita, permite temporalmente instalar desde esa aplicación, confirma la instalación y revoca el permiso después. Abre Folio.

## ADB

En Ajustes → Sobre la tablet, toca repetidamente la versión de MIUI o HyperOS hasta activar las opciones de desarrollador. En Ajustes adicionales → Opciones de desarrollador activa Depuración USB. Conecta un cable de datos y autoriza solo el ordenador de confianza. Desde platform-tools o con adb en PATH, sustituye SERIAL por el identificador de la tablet.

```sh
adb devices -l
adb -s SERIAL shell getprop ro.build.version.release
adb -s SERIAL shell getprop ro.build.version.sdk
adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
adb -s SERIAL shell am start -n dev.folio/.MainActivity
adb -s SERIAL logcat -s Folio AndroidRuntime
```

Si el dispositivo indica unauthorized, desbloquea la pantalla y revisa el aviso RSA. Desactiva depuración al terminar.
