package com.zabletmist.gestortiempo.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** Tiempo hecho en un día. [fecha] es el epochDay. */
@Entity(tableName = "registros")
data class Registro(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val minutos: Int,
)

/** Cursos bíblicos de un mes. [mes] tiene la forma "2026-11". */
@Entity(tableName = "cursos")
data class Cursos(
    @PrimaryKey val mes: String,
    val cantidad: Int,
)

/** Una revisita o estudio. [proxima] y [ultima] son epochDay (o null). */
@Entity(tableName = "revisitas")
data class Revisita(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val direccion: String = "",
    val nota: String = "",
    val proxima: Long? = null,
    val ultima: Long? = null,
    val estudio: Boolean = false,
)

/**
 * Una visita concreta a una revisita. [fecha] es el epochDay. [nota] es la nota de ESE encuentro;
 * la nota general de la persona vive en [Revisita.nota]. Al borrar la revisita se borran sus visitas.
 */
@Entity(
    tableName = "visitas",
    foreignKeys = [
        ForeignKey(
            entity = Revisita::class,
            parentColumns = ["id"],
            childColumns = ["revisitaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("revisitaId")],
)
data class Visita(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val revisitaId: Long,
    val fecha: Long,
    val nota: String = "",
)

@Dao
interface GestorDao {
    // Registros
    @Query("SELECT * FROM registros WHERE fecha BETWEEN :desde AND :hasta ORDER BY fecha DESC, id DESC")
    fun registros(desde: Long, hasta: Long): Flow<List<Registro>>

    /** Fecha (epochDay) del registro más antiguo, o null si no hay ninguno. */
    @Query("SELECT MIN(fecha) FROM registros")
    fun primerRegistro(): Flow<Long?>

    @Query("SELECT COALESCE(SUM(minutos), 0) FROM registros WHERE fecha BETWEEN :desde AND :hasta")
    suspend fun total(desde: Long, hasta: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(registro: Registro)

    @Update
    suspend fun actualizar(registro: Registro)

    @Delete
    suspend fun borrar(registro: Registro)

    // Cursos bíblicos
    @Query("SELECT cantidad FROM cursos WHERE mes = :mes")
    fun cursos(mes: String): Flow<Int?>

    @Query("SELECT cantidad FROM cursos WHERE mes = :mes")
    suspend fun cursosActual(mes: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarCursos(cursos: Cursos)

    // Revisitas
    @Query(
        "SELECT * FROM revisitas ORDER BY CASE WHEN proxima IS NULL THEN 1 ELSE 0 END, " +
            "proxima ASC, nombre COLLATE NOCASE ASC",
    )
    fun revisitas(): Flow<List<Revisita>>

    @Query("SELECT * FROM revisitas WHERE id = :id")
    suspend fun revisita(id: Long): Revisita?

    /** Número de revisitas con próxima visita hoy o atrasada (la insignia de la barra inferior). */
    @Query("SELECT COUNT(*) FROM revisitas WHERE proxima IS NOT NULL AND proxima <= :hoy")
    fun contarPendientes(hoy: Long): Flow<Int>

    /**
     * Crea o actualiza una revisita SIN borrarla primero. Con REPLACE, SQLite borra la fila vieja y
     * la vuelve a insertar, y eso dispara el ON DELETE CASCADE de `visitas`: se perdería el historial.
     */
    @Upsert
    suspend fun guardarRevisita(revisita: Revisita): Long

    /** Inserta una revisita nueva y devuelve su id (se usa al importar un respaldo). */
    @Insert
    suspend fun insertarRevisitaNueva(revisita: Revisita): Long

    /** Edita solo los datos de la persona: nunca toca `ultima` ni el historial. */
    @Query(
        "UPDATE revisitas SET nombre = :nombre, direccion = :direccion, nota = :nota, " +
            "proxima = :proxima, estudio = :estudio WHERE id = :id",
    )
    suspend fun editarRevisita(
        id: Long,
        nombre: String,
        direccion: String,
        nota: String,
        proxima: Long?,
        estudio: Boolean,
    )

    @Query("UPDATE revisitas SET ultima = :ultima, proxima = :proxima WHERE id = :id")
    suspend fun actualizarSeguimiento(id: Long, ultima: Long?, proxima: Long?)

    @Delete
    suspend fun borrarRevisita(revisita: Revisita)

    // Visitas
    @Query("SELECT * FROM visitas WHERE revisitaId = :revisitaId ORDER BY fecha DESC, id DESC")
    fun visitasDe(revisitaId: Long): Flow<List<Visita>>

    @Query("SELECT * FROM visitas WHERE revisitaId = :revisitaId ORDER BY fecha DESC, id DESC")
    suspend fun visitasDeActual(revisitaId: Long): List<Visita>

    /** Todas las visitas, en el orden en que se registraron (lo que usa el respaldo). */
    @Query("SELECT * FROM visitas ORDER BY id")
    suspend fun todasVisitas(): List<Visita>

    @Query("SELECT MAX(fecha) FROM visitas WHERE revisitaId = :revisitaId")
    suspend fun fechaUltimaVisita(revisitaId: Long): Long?

    @Insert
    suspend fun insertarVisita(visita: Visita): Long

    /** Devuelve las visitas con sus mismos ids (Deshacer al borrar una revisita). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restaurarVisitas(visitas: List<Visita>)

    @Delete
    suspend fun borrarVisita(visita: Visita)

    // Respaldo
    @Query("SELECT * FROM registros")
    suspend fun todosRegistros(): List<Registro>

    @Query("SELECT * FROM cursos")
    suspend fun todosCursos(): List<Cursos>

    @Query("SELECT * FROM revisitas")
    suspend fun todasRevisitas(): List<Revisita>

    @Query("DELETE FROM visitas")
    suspend fun borrarVisitas()

    @Query("DELETE FROM registros")
    suspend fun borrarRegistros()

    @Query("DELETE FROM cursos")
    suspend fun borrarCursos()

    @Query("DELETE FROM revisitas")
    suspend fun borrarRevisitas()
}

/**
 * Sentencias de la migración 2 → 3. Viven aparte (Kotlin puro) para poder probarlas sin Android.
 * El texto de la tabla y del índice debe coincidir con la entidad [Visita]: Room lo valida al abrir.
 */
internal object SqlMigracion2a3 {
    val SENTENCIAS: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `visitas` (" +
            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`revisitaId` INTEGER NOT NULL, " +
            "`fecha` INTEGER NOT NULL, " +
            "`nota` TEXT NOT NULL, " +
            "FOREIGN KEY(`revisitaId`) REFERENCES `revisitas`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_visitas_revisitaId` ON `visitas` (`revisitaId`)",
        // Cada "última visita" antigua pasa a ser una entrada del historial, sin nota.
        "INSERT INTO `visitas` (`revisitaId`, `fecha`, `nota`) " +
            "SELECT `id`, `ultima`, '' FROM `revisitas` WHERE `ultima` IS NOT NULL",
    )
}

private val MIGRACION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `revisitas` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`nombre` TEXT NOT NULL, `direccion` TEXT NOT NULL, `nota` TEXT NOT NULL, " +
                "`proxima` INTEGER, `ultima` INTEGER, `estudio` INTEGER NOT NULL)",
        )
    }
}

internal val MIGRACION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        SqlMigracion2a3.SENTENCIAS.forEach { db.execSQL(it) }
    }
}

@Database(
    entities = [Registro::class, Cursos::class, Revisita::class, Visita::class],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): GestorDao

    companion object {
        @Volatile private var instancia: AppDatabase? = null

        fun obtener(contexto: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    contexto.applicationContext,
                    AppDatabase::class.java,
                    "gestor_tiempo.db",
                ).addMigrations(MIGRACION_1_2, MIGRACION_2_3).build().also { instancia = it }
            }
    }
}
