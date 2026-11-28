# Gestor del Tiempo de Predicación — Kotlin

Migración inicial de Python + Kivy a Kotlin + Jetpack Compose.

El código está separado en `Modelo.kt`, `Repositorio.kt` y `MainActivity.kt` para distinguir
la lógica de datos, la persistencia y la interfaz.

## Incluye

- Creación, selección y eliminación de usuarios.
- Registro diario de horas y minutos.
- Edición y eliminación de registros.
- Cursos bíblicos.
- Estadísticas del período actual.
- Historial mensual y copia de resúmenes al portapapeles.
- Reinicio automático o manual del período.
- Ajuste persistente del tamaño de texto.
- Exportación del respaldo JSON mediante el selector de archivos de Android.
- Flujo de GitHub Actions para generar un APK debug.

## Datos y compatibilidad

La aplicación conserva el formato JSON de siete elementos que utilizaba `DBTP.json`.
En la primera ejecución copia `app/src/main/assets/DBTP.json` al almacenamiento privado
de la aplicación. También lee `configuracion.json` para recuperar el tamaño de texto inicial
y luego conserva los cambios en preferencias de Android. Así se incorpora el archivo de datos incluido en el proyecto original.
Los datos se guardan después en el almacenamiento privado de Android. La opción de respaldo
abre el selector de documentos de Android para guardar una copia JSON en una ubicación elegida.

**Importante:** Android asigna almacenamiento privado a cada instalación. Esta versión
permite exportar respaldos, pero todavía no incluye una opción para importar/restaurar
uno desde la interfaz. Para cargar datos antiguos en una instalación nueva, reemplaza
`app/src/main/assets/DBTP.json` por el respaldo antes de compilar e instalar por primera
vez. Si la aplicación ya creó su archivo privado `DBTP.json`, cambiar el asset no lo
sobrescribe. La aplicación no solicita permisos generales de almacenamiento.

## Compilar con GitHub Actions desde Android

1. Crea un repositorio nuevo en GitHub.
2. Sube el contenido de este proyecto a la rama `main` (no subas la carpeta contenedora ZIP).
3. Abre la pestaña **Actions** del repositorio.
4. Selecciona **Compilar APK Android** y pulsa **Run workflow**.
5. Cuando termine, abre la ejecución y descarga el artefacto `gestor-tiempo-apk`.
6. Dentro encontrarás `app-debug.apk`.

También se compila automáticamente al hacer `push` a `main`.

## Compilar localmente

Requiere JDK 17 y Gradle 8.9 o compatible:

```bash
gradle assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## Identificadores

- Application ID: `org.comunidad.gestortiempo`
- Versión: `1.0`
- SDK mínimo: Android 6.0 (API 23)
