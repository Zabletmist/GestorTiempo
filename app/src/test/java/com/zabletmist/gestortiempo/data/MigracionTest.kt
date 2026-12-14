package com.zabletmist.gestortiempo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprueba el texto de la migración 2 → 3. Que el SQL se ejecuta de verdad sobre una base con datos
 * de la versión 2 se verifica aparte con SQLite; aquí se protege que nadie lo cambie sin querer.
 */
class MigracionTest {
    private val sql = SqlMigracion2a3.SENTENCIAS

    @Test fun sonTresSentenciasEnEsteOrden() {
        assertEquals(3, sql.size)
        assertTrue(sql[0].startsWith("CREATE TABLE"))
        assertTrue(sql[1].startsWith("CREATE INDEX"))
        assertTrue(sql[2].startsWith("INSERT INTO"))
    }

    @Test fun creaLaTablaVisitasConSusColumnas() {
        val crea = sql[0]
        assertTrue(crea.contains("`visitas`"))
        assertTrue(crea.contains("`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"))
        assertTrue(crea.contains("`revisitaId` INTEGER NOT NULL"))
        assertTrue(crea.contains("`fecha` INTEGER NOT NULL"))
        assertTrue(crea.contains("`nota` TEXT NOT NULL"))
    }

    @Test fun laClaveForaneaBorraEnCascada() {
        val crea = sql[0]
        assertTrue(crea.contains("FOREIGN KEY(`revisitaId`) REFERENCES `revisitas`(`id`)"))
        assertTrue(crea.contains("ON UPDATE NO ACTION ON DELETE CASCADE"))
    }

    @Test fun elIndiceTieneElNombreQueRoomEspera() {
        assertTrue(sql[1].contains("`index_visitas_revisitaId` ON `visitas` (`revisitaId`)"))
    }

    @Test fun conviertePorCadaUltimaNoNulaUnaVisitaSinNota() {
        val relleno = sql[2]
        assertTrue(relleno.contains("INSERT INTO `visitas` (`revisitaId`, `fecha`, `nota`)"))
        assertTrue(relleno.contains("SELECT `id`, `ultima`, '' FROM `revisitas` WHERE `ultima` IS NOT NULL"))
    }

    @Test fun noBorraNiModificaDatosExistentes() {
        // No buscar palabras sueltas: "ON DELETE CASCADE" es parte de la clave
        // foránea y no una sentencia DELETE. Solo se prohíben comandos destructivos
        // cuando aparecen como instrucción SQL principal.
        val comandoDestructivo = Regex("(?i)^\\s*(DROP|DELETE|UPDATE|ALTER|TRUNCATE)\\b")
        sql.forEach { sentencia ->
            assertFalse(
                "La migración no debe ejecutar una sentencia destructiva: $sentencia",
                comandoDestructivo.containsMatchIn(sentencia),
            )
        }
    }
}
