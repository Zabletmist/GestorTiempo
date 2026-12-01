package com.zabletmist.gestortiempo.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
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

@Dao
interface GestorDao {
    // Registros
    @Query("SELECT * FROM registros WHERE fecha BETWEEN :desde AND :hasta ORDER BY fecha DESC, id DESC")
    fun registros(desde: Long, hasta: Long): Flow<List<Registro>>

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarRevisita(revisita: Revisita)

    @Delete
    suspend fun borrarRevisita(revisita: Revisita)

    // Respaldo
    @Query("SELECT * FROM registros")
    suspend fun todosRegistros(): List<Registro>

    @Query("SELECT * FROM cursos")
    suspend fun todosCursos(): List<Cursos>

    @Query("SELECT * FROM revisitas")
    suspend fun todasRevisitas(): List<Revisita>

    @Query("DELETE FROM registros")
    suspend fun borrarRegistros()

    @Query("DELETE FROM cursos")
    suspend fun borrarCursos()

    @Query("DELETE FROM revisitas")
    suspend fun borrarRevisitas()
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

@Database(entities = [Registro::class, Cursos::class, Revisita::class], version = 2, exportSchema = false)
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
                ).addMigrations(MIGRACION_1_2).build().also { instancia = it }
            }
    }
}
