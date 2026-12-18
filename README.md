# Mi Predicación

Aplicación Android para registrar el tiempo de predicación, organizar cursos bíblicos y dar seguimiento a revisitas. El repositorio de código se llama **GestorTiempo**.

[![Compilar APK](https://github.com/Zabletmist/GestorTiempo/actions/workflows/build.yml/badge.svg)](https://github.com/Zabletmist/GestorTiempo/actions/workflows/build.yml)

## Funciones

- Registro de tiempo por fecha, con edición, eliminación y opción para deshacer.
- Cronómetro de salida que conserva su estado al cerrar la aplicación.
- Meta mensual y cálculo orientativo del tiempo necesario por salida.
- Recuento mensual de cursos bíblicos y resumen para copiar o compartir.
- Revisitas con datos de contacto, próxima visita, estudios e historial de encuentros.
- Búsqueda y filtros para organizar las revisitas.
- Progreso mensual y anual, con opción de año de servicio o año natural.
- Widget de resumen y recordatorio opcional para el último día del mes.
- Tema oscuro, claro o del sistema y tamaño de texto ajustable.
- Exportación e importación manual de datos.

## Descargar e instalar

La compilación actual del proyecto está configurada como **1.2** (`versionCode 3`). El repositorio todavía no tiene una publicación en GitHub Releases; el APK se obtiene del artefacto de GitHub Actions:

1. Abre [GitHub Actions](https://github.com/Zabletmist/GestorTiempo/actions).
2. Selecciona la ejecución correcta de **Compilar APK**.
3. Descarga el artefacto `GestorTiempo-APK`, extráelo e instala el APK.

La aplicación requiere Android 8.0 (API 26) o posterior. Para actualizar una instalación existente, conserva la misma clave de firma; no desinstales la aplicación antes de actualizar si necesitas mantener sus datos.

## Desarrollo

El proyecto utiliza Kotlin, Jetpack Compose, Material 3, Room, SharedPreferences, JUnit 4 y Gradle. Requiere JDK 17, Android SDK 35 y Gradle 8.9.

Desde un entorno que tenga Android SDK y Gradle 8.9 configurados:

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

El repositorio no incluye Gradle Wrapper (`gradlew`); por eso los comandos anteriores requieren una instalación local de Gradle. La compilación automatizada está definida en [`.github/workflows/build.yml`](.github/workflows/build.yml).

## Documentación técnica

- [Arquitectura y estructura del código](docs/ARQUITECTURA.md)
- [Datos, privacidad y respaldos](docs/DATOS-Y-RESPALDOS.md)
- [Compilación, pruebas y publicación](docs/COMPILACION-Y-PUBLICACION.md)

## Privacidad

La aplicación no solicita el permiso `INTERNET` ni utiliza un servidor o una cuenta propia. Los datos principales se guardan localmente, pero el manifiesto permite las copias de seguridad de Android (`allowBackup=true`): el sistema podría incluir datos de la aplicación en un respaldo automático o en una transferencia entre dispositivos, según la configuración del dispositivo. Consulta [Datos, privacidad y respaldos](docs/DATOS-Y-RESPALDOS.md).

El respaldo manual se exporta como texto sin cifrar. Puede contener nombres, direcciones y notas privadas; guárdalo en una ubicación protegida.

## Ayuda

Para informar de errores o proponer mejoras, utiliza [GitHub Issues](https://github.com/Zabletmist/GestorTiempo/issues).

## Licencia

El código original de este proyecto se distribuye bajo [Apache License 2.0](LICENSE). La licencia permite utilizar, modificar y redistribuir el proyecto bajo sus condiciones; no obliga a publicar las modificaciones de una versión derivada.

Las dependencias y recursos de terceros conservan sus propias licencias.

## Autoría y alcance

Desarrollo: **Zabletmist**. Titular del copyright del código original: **Abner Suárez Gálvez**.

Mi Predicación es un proyecto independiente. No es una aplicación oficial ni está afiliada, respaldada o patrocinada por Watch Tower Bible and Tract Society of Pennsylvania.
