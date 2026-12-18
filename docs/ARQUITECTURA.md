# Arquitectura y estructura del código

Este documento describe la organización que tiene el código en la rama `main`. El repositorio y proyecto Android se llaman `GestorTiempo`; el nombre visible de la aplicación es **Mi Predicación**.

## Tecnologías y capas

- **Kotlin:** lenguaje principal.
- **Jetpack Compose y Material 3:** interfaz.
- **Room:** persistencia de registros, cursos, revisitas e historial de visitas.
- **SharedPreferences:** preferencias y estado del cronómetro.
- **JUnit 4:** pruebas unitarias de lógica.

El código de la aplicación se organiza en tres áreas:

### `dominio/`

Reglas y cálculos de Kotlin que no dependen de la interfaz Android: formato de tiempo y fechas, límites, metas, progreso, resumen, filtros del panel de revisitas, seguimiento de visitas y cálculo del próximo recordatorio.

### `data/`

Entidades y DAO de Room, creación de la base de datos, preferencias, formato de respaldo y papelera temporal para deshacer eliminaciones de revisitas.

### `ui/`

Pantallas Compose y componentes visuales. `MainViewModel` coordina los flujos de datos, la persistencia y los eventos de la interfaz. No es la capa donde se definen los cálculos de dominio.

Los componentes Android de nivel superior incluyen `MainActivity.kt`, `Recordatorio.kt` y `ResumenWidget.kt`.

## Modelo de datos

La base Room se llama `gestor_tiempo.db` y actualmente declara la versión **3**.

| Tabla | Propósito |
|---|---|
| `registros` | Minutos registrados en una fecha. La fecha se guarda como `epochDay`. |
| `cursos` | Cantidad de cursos por mes, con clave textual `AAAA-MM`. |
| `revisitas` | Nombre, dirección, nota general, próxima visita, última visita y marca de estudio. |
| `visitas` | Historial de encuentros. Cada fila apunta a una revisita mediante `revisitaId`. |

La tabla `visitas` tiene una clave foránea hacia `revisitas` con `ON DELETE CASCADE`: al eliminar una revisita, SQLite elimina también su historial. Por eso la edición de una revisita actualiza sus campos sin reemplazar la fila.

## Migraciones

La base declara estas migraciones:

- **1 → 2:** crea la tabla `revisitas`.
- **2 → 3:** crea `visitas`, su índice y convierte el campo `ultima` de cada revisita antigua en una entrada del historial sin nota.

La prueba `MigracionTest` comprueba el contenido y el orden de las sentencias SQL. En la rama revisada no encontré una prueba instrumentada que ejecute esas migraciones sobre una base Room/SQLite creada con el esquema de una versión anterior. Por tanto, el test actual no sustituye una prueba de migración real con datos previos.

Además, la base declara `exportSchema = false`, así que el repositorio no contiene snapshots versionados del esquema Room. Como mejora técnica, conviene habilitar la exportación del esquema y añadir pruebas de migración con bases de datos reales de las versiones anteriores antes de ampliar mucho la distribución.

## Coordinación y operaciones

- `MainViewModel` expone datos como flujos y coordina la interfaz.
- Las operaciones relacionadas con registrar, borrar o restaurar visitas utilizan transacciones de Room.
- Un `Mutex` serializa operaciones concurrentes sobre revisitas para evitar que una acción de deshacer se adelante al borrado.
- La papelera de revisitas vive en memoria y conserva temporalmente una revisita con su historial mientras el aviso «Deshacer» está vigente. No es una papelera persistente: si el proceso termina, ese estado temporal se pierde.
- La importación reemplaza los datos de Room dentro de una transacción y vuelve a asignar identificadores internos a las revisitas, enlazando después sus visitas con los nuevos identificadores.

## Widget y recordatorio

`ResumenWidget.kt` presenta el total del mes, el avance respecto a la meta y controles para iniciar o terminar el cronómetro.

`Recordatorio.kt` programa un aviso para las 20:00 del último día del mes. Utiliza `AlarmManager.setAndAllowWhileIdle`, que no es una alarma exacta; Android puede retrasarla por sus políticas de ahorro de energía. La aplicación vuelve a programarla al recibir el aviso y después del reinicio del dispositivo, si la opción sigue activa.
