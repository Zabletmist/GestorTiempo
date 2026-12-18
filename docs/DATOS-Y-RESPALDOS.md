# Datos, privacidad y respaldos

## Dónde se guardan los datos

La aplicación no solicita el permiso `android.permission.INTERNET` y no utiliza un servidor ni una cuenta propia.

Los datos de la aplicación se guardan en el almacenamiento privado de Android:

- Room (`gestor_tiempo.db`): registros de tiempo, cursos bíblicos, revisitas e historial de visitas.
- SharedPreferences (`ajustes`): nombre configurado, meta, días de salida, recordatorio, tema, tamaño de texto, tipo de año y estado del cronómetro.

Los datos de revisitas pueden incluir nombres, direcciones y notas personales. Trata el dispositivo y los archivos exportados como información privada.

## Copias automáticas de Android

El manifiesto declara `android:allowBackup="false"` y añade reglas explícitas de exclusión para los datos privados. `backup_rules.xml` cubre Android 11 y anteriores; `data_extraction_rules.xml` excluye los datos tanto de las copias en la nube como de las transferencias directas entre dispositivos en Android 12 y posteriores. Se excluyen bases de datos, preferencias, archivos y almacenamiento externo.

Esto no impide que una persona exporte manualmente un respaldo, que el fabricante implemente mecanismos propios fuera del control de la aplicación o que el usuario copie archivos exportados a otros servicios. Los respaldos manuales deben tratarse como información privada.

Documentación oficial: [Back up user data with Auto Backup](https://developer.android.com/identity/data/autobackup).

## Respaldo manual

La opción **Opciones → Respaldo de datos** permite exportar e importar los registros. Al exportar, el cifrado con contraseña está seleccionado por defecto, pero se puede desactivar para generar un archivo de texto plano.

- **Cifrado activado:** AES-256-GCM; la clave se deriva de la contraseña mediante PBKDF2-HMAC-SHA-256. Se exige una contraseña de al menos 12 caracteres. La contraseña no se guarda en la aplicación.
- **Cifrado desactivado:** se genera el formato de texto `GESTOR-TIEMPO 2` sin cifrar. Cualquier persona con acceso al archivo puede leerlo.

El respaldo puede contener:

- Tiempo registrado y cursos por mes.
- Nombres, direcciones y notas generales de revisitas.
- Fechas y notas individuales del historial de visitas.
- Ajustes personales de la aplicación.

Guarda los archivos en un lugar privado. No publiques respaldos en GitHub ni los adjuntes a incidencias públicas. Si pierdes la contraseña de un archivo cifrado, no se podrá recuperar su contenido.

### Compatibilidad de importación

La aplicación detecta automáticamente los archivos cifrados y solicita su contraseña. Los respaldos antiguos de texto plano siguen siendo compatibles; no necesitan contraseña.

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
