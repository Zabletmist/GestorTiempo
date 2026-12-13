# GestorTiempo

App Android para llevar el tiempo de predicación. Kotlin + Jetpack Compose + Room.

## Qué hace

- **Tiempo:** registra horas y minutos de cualquier día (hoy, ayer u otra fecha), con edición y borrado con "Deshacer".
- **Cronómetro:** cuenta la salida aunque cierres la app y la guarda al terminar. También se controla desde el widget.
- **Meta mensual:** barra de progreso y cálculo de cuánto hacer en cada salida según los días que elijas.
- **Cursos bíblicos** por mes y **resumen** para copiar o compartir.
- **Revisitas:** nombre, dirección, nota general, próxima visita y estudio bíblico, con **historial de visitas** (cada visita tiene su fecha y su propia nota), panel de atrasadas / hoy / próximas, búsqueda (nombre, dirección y nota) y filtros: Todas, Pendientes, Atrasadas, Hoy, Estudios y Sin fecha.
- **Progreso:** año de servicio (septiembre a agosto), gráfica por mes y comparación con el mes anterior.
- **Recordatorio** de fin de mes, **tema** oscuro / claro / del sistema y **tamaño de letra** ajustable.
- **Respaldo:** exportar e importar todos los datos (incluido el historial de visitas) en un archivo de texto.

## Datos

Todo se guarda en una base de datos Room privada de la app (sin JSON), versión 3 (migraciones 1 → 2 y 2 → 3, sin
borrado destructivo). Las visitas viven en la tabla `visitas`, con clave foránea a `revisitas` y `ON DELETE CASCADE`;
por eso las revisitas se guardan con `@Upsert`/`UPDATE` y nunca con `INSERT OR REPLACE`, que borraría el historial.

El respaldo manual es un archivo de texto (`GESTOR-TIEMPO 2`, una línea por dato: `R` registro, `C` cursos,
`V;id;…` revisita, `H;idRevisita;fecha;nota` visita, `A` ajuste). Se siguen aceptando los respaldos `GESTOR-TIEMPO 1`:
la «última visita» de cada revisita pasa a ser una entrada del historial sin nota. Una versión desconocida se rechaza.
Al importar se valida cada línea antes de tocar la base, se muestra un resumen y se reemplazan los datos dentro de una
transacción (primero los contactos, después sus visitas); un archivo vacío, dañado o a medias no borra nada.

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
ajustes, respaldo v1/v2, visitas, panel de revisitas, papelera del Deshacer y texto de la migración). En GitHub Actions el trabajo `build` depende de que `pruebas` termine correctamente;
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
