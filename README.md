# GestorTiempo

App Android para llevar el tiempo de predicación. Kotlin + Jetpack Compose + Room.

## Qué hace

- **Tiempo:** registra horas y minutos de cualquier día (hoy, ayer u otra fecha), con edición y borrado con "Deshacer".
- **Cronómetro:** cuenta la salida aunque cierres la app y la guarda al terminar. También se controla desde el widget.
- **Meta mensual:** barra de progreso y cálculo de cuánto hacer en cada salida según los días que elijas.
- **Cursos bíblicos** por mes y **resumen** para copiar o compartir.
- **Revisitas:** nombre, dirección, nota, próxima visita y estudio bíblico.
- **Progreso:** año de servicio (septiembre a agosto), gráfica por mes y comparación con el mes anterior.
- **Recordatorio** de fin de mes, **tema** oscuro / claro / del sistema y **tamaño de letra** ajustable.
- **Respaldo:** exportar e importar todos los datos en un archivo de texto.

## Datos

Todo se guarda en una base de datos Room privada de la app (sin JSON). El respaldo manual es un archivo de texto
(`GESTOR-TIEMPO 1`, una línea por dato). Al importar se valida cada línea, se muestra un resumen y se
reemplazan los datos de forma atómica; un archivo vacío o dañado no borra nada.

El archivo de respaldo no está cifrado y puede contener nombres, direcciones y notas de revisitas. Guárdalo
en una ubicación privada y evita compartirlo públicamente.

## Arquitectura

Tres capas; cada regla vive en un solo lugar:

- `dominio/` — lógica pura de Kotlin, sin Android: formato (`Formato`), progreso del año (`Progreso`), meta y
  salidas restantes (`Meta`), texto del resumen (`Resumen`), próximo recordatorio (`Recordatorios`),
  ajustes (`Modelos`, `AjustesMapa`) y los límites de datos (`Limites`). Es lo que se prueba.
- `data/` — entidades, DAO y base Room, `AjustesPrefs` (preferencias y cronómetro) y `Respaldo` (formato de texto).
- `ui/` — pantallas Compose. `MainViewModel` solo coordina; `Inicio*`, `HojaTiempo`, `Ajustes`, `Revisitas`,
  `Progreso`, `Raiz`, `Tema` y `Util` (componentes compartidos).
- `Recordatorio.kt` y `ResumenWidget.kt` — notificación de fin de mes y widget.

Para cambiar un límite (por ejemplo, el máximo de horas de meta) se edita `dominio/Limites.kt`: la interfaz,
el respaldo y el ViewModel lo usan desde ahí.

## Pruebas

`gradle testDebugUnitTest` ejecuta las pruebas de `app/src/test` (formato, progreso, meta, recordatorio,
ajustes y respaldo). En GitHub Actions el trabajo `build` depende de que `pruebas` termine correctamente;
el informe queda como artefacto.

## Compilar

GitHub Actions compila un APK debug al hacer `push` a `main` (o con **Run workflow**). El APK queda en el
artefacto de la ejecución. En local: JDK 17 y Gradle 8.9, `gradle assembleDebug`.

## Firma del APK

Para que cada versión nueva se instale **encima** de la anterior (sin desinstalar ni perder datos) todos los APK
deben ir firmados con la misma llave. La llave no está en el repositorio: se guarda como secretos de GitHub
(`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) y el workflow la usa al compilar. Antes
de compilar, el workflow exige los cuatro secretos y valida que la keystore pueda abrirse con el alias indicado;
si falta un secreto o la validación falla, el proceso se detiene y no genera un APK con una firma temporal.
Guarda una copia de la keystore fuera de GitHub: si se pierde, las actualizaciones futuras no se podrán instalar
sobre las anteriores.

## Identificadores

- Application ID: `com.zabletmist.gestortiempo`
- SDK mínimo: Android 8.0 (API 26)
