# Datos, privacidad y respaldos

## Dónde se guardan los datos

La aplicación no solicita el permiso `android.permission.INTERNET` y no utiliza un servidor ni una cuenta propia.

Los datos de la aplicación se guardan en el almacenamiento privado de Android:

- Room (`gestor_tiempo.db`): registros de tiempo, cursos bíblicos, revisitas e historial de visitas.
- SharedPreferences (`ajustes`): nombre configurado, meta, días de salida, recordatorio, tema, tamaño de texto, tipo de año y estado del cronómetro.

Los datos de revisitas pueden incluir nombres, direcciones y notas personales. Trata el dispositivo y los archivos exportados como información privada.

## Copias automáticas de Android

El manifiesto actual declara `android:allowBackup="true"` y el repositorio no contiene reglas `fullBackupContent` ni `dataExtractionRules` para excluir datos.

Esto significa que Android puede incluir datos privados de la aplicación en Auto Backup o en una transferencia entre dispositivos, según la versión de Android, el fabricante y la configuración de copia de seguridad del usuario. La aplicación no realiza por sí misma una sincronización con un servidor, pero tampoco debe describirse como si los datos nunca pudieran salir del dispositivo.

Documentación oficial: [Back up user data with Auto Backup](https://developer.android.com/identity/data/autobackup).

**Punto pendiente de decisión:** conservar el respaldo automático del sistema o definir reglas de inclusión/exclusión más restrictivas. La decisión debe tener en cuenta que los datos de revisitas pueden ser sensibles.

## Respaldo manual

La opción **Opciones → Respaldo de datos** permite exportar e importar los registros en un archivo de texto plano. No está cifrado.

El archivo puede contener:

- Tiempo registrado y cursos por mes.
- Nombres, direcciones y notas generales de revisitas.
- Fechas y notas individuales del historial de visitas.
- Ajustes personales de la aplicación.

Guárdalo en un lugar privado. No lo publiques en GitHub, no lo adjuntes a incidencias públicas y evita compartirlo sin revisar su contenido.

## Formato del archivo

La versión que se genera actualmente es `GESTOR-TIEMPO 2`. Cada línea representa un elemento; los campos de texto se codifican para que separadores y saltos de línea no rompan el formato.

| Registro | Estructura | Significado |
|---|---|---|
| Cabecera | `GESTOR-TIEMPO 2` | Identifica la versión del formato. |
| `R` | `R;fecha;minutos` | Registro de tiempo. |
| `C` | `C;AAAA-MM;cantidad` | Cursos de un mes. |
| `V` | `V;id;nombre;direccion;nota;proxima;ultima;estudio` | Revisita. El identificador es interno al archivo. |
| `H` | `H;idRevisita;fecha;nota` | Visita asociada a una revisita del archivo. |
| `A` | `A;clave;valor` | Ajuste. |

Las fechas se representan como `epochDay`. Una fecha opcional ausente se representa con `-`. En los registros `V`, el campo `estudio` usa `1` o `0`.

Los ajustes conocidos usan estas claves: `nombre`, `meta`, `dias`, `tamano`, `tema`, `recordatorio` y `anioEnero`.

### Compatibilidad

El importador también reconoce `GESTOR-TIEMPO 1`. En ese formato antiguo, las revisitas no llevaban identificador y no existían registros `H`; el dato `ultima` se convierte en una entrada histórica sin nota.

Las versiones de formato desconocidas se rechazan.

## Qué ocurre al importar

1. La aplicación lee y valida el archivo antes de modificar la base.
2. Se prepara un resumen de los datos reconocidos y, si hay líneas inválidas, se indica cuántas se ignorarán.
3. La persona confirma expresamente la importación.
4. Los datos actuales de Room se reemplazan dentro de una transacción; los identificadores de revisitas se regeneran y se enlazan sus visitas.
5. Los ajustes del archivo se aplican a las preferencias.

La importación no combina el respaldo con los datos actuales: **los reemplaza**. Un archivo ajeno, de versión desconocida, vacío o sin datos válidos no se importa. Si hay líneas dañadas, pueden descartarse mientras se conservan las líneas válidas, por lo que conviene revisar el resumen antes de confirmar.
