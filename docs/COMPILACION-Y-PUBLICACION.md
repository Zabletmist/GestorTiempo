# Compilación, pruebas y publicación

## Entorno del proyecto

| Componente | Versión configurada |
|---|---|
| JDK | 17 |
| Gradle utilizado por GitHub Actions | 8.9 |
| Android Gradle Plugin | 8.7.3 |
| Kotlin | 2.0.21 |
| KSP | 2.0.21-1.0.28 |
| `compileSdk` | 35 |
| `targetSdk` | 35 |
| `minSdk` | 26 (Android 8.0) |

El repositorio no contiene Gradle Wrapper (`gradlew` ni `gradle/wrapper`). GitHub Actions instala Gradle 8.9 explícitamente. Para compilar localmente hay que tener Gradle 8.9, JDK 17 y Android SDK 35 configurados.

## Comandos locales

Desde la raíz del repositorio:

```bash
gradle testDebugUnitTest
```

Ejecuta las pruebas unitarias de `app/src/test`.

Para generar un APK de depuración:

```bash
gradle assembleDebug
```

El APK debug no equivale al artefacto Release firmado que produce el workflow.

## GitHub Actions

El workflow está en `.github/workflows/build.yml`.

Se ejecuta:
- Al hacer `push` a la rama `main`.
- Manualmente mediante `workflow_dispatch`.

Tiene dos trabajos:

1. **`pruebas`:** instala JDK 17 y Gradle 8.9, ejecuta `gradle testDebugUnitTest` y publica el informe como `informe-de-pruebas`.
2. **`build`:** depende de que `pruebas` termine correctamente. Prepara y valida la clave de firma, compila `assembleRelease` y publica el APK como `GestorTiempo-APK`.

La variante Release tiene R8/minificación y reducción de recursos activadas.

## Firma del APK

La compilación de distribución usa una keystore externa al repositorio. El workflow requiere estos secretos:

- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

El workflow reconstruye la keystore en el directorio temporal del runner y valida que se pueda abrir con el alias esperado antes de compilar. Si falta un secreto o la validación falla, el trabajo se detiene.

La misma aplicación solo puede actualizarse encima de una instalación existente si el nuevo APK conserva el mismo `applicationId` y está firmado con la misma clave. El identificador actual es `com.zabletmist.gestortiempo`.

No guardes la keystore ni sus contraseñas en el repositorio. Conserva copias seguras de la keystore fuera de GitHub: perderla puede impedir que futuras versiones se instalen sobre las existentes.

En una compilación local, `assembleDebug` puede usar la clave debug de Android. Para generar un Release firmado localmente hay que proporcionar la ruta de `KEYSTORE_FILE` y las variables `KEYSTORE_PASSWORD`, `KEY_ALIAS` y `KEY_PASSWORD`; el workflow ya configura esos valores a partir de los secretos.

## Versión actual y artefactos

La configuración de la aplicación declara `versionName = "1.2"` y `versionCode = 3`.

En la revisión del 18 de diciembre de 2026, la ejecución [50332166352](https://github.com/Zabletmist/GestorTiempo/actions/runs/50332166352) completó los trabajos de pruebas y compilación. Produjo los artefactos `GestorTiempo-APK` e `informe-de-pruebas`.

El repositorio todavía no tiene publicaciones en GitHub Releases. Los artefactos de Actions son el mecanismo de descarga actual; no deben confundirse con una versión etiquetada y publicada como Release.

## Alcance de las pruebas

La suite actual cubre funciones de dominio, filtros, seguimiento de visitas, preferencias, formato de respaldo y comprobaciones del texto SQL de la migración.

La prueba `MigracionTest` comprueba las sentencias de la migración 2 → 3 como texto; no ejecuta la migración sobre una base Room/SQLite antigua. Antes de distribuir ampliamente, conviene añadir pruebas reales de migración y conservar snapshots del esquema Room.
