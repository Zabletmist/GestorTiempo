package org.comunidad.gestortiempo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

class Repositorio(private val context: Context) {
    private val archivo = File(context.filesDir, "DBTP.json")
    private val prefs = context.getSharedPreferences("configuracion", Context.MODE_PRIVATE)

    init {
        if (!archivo.exists()) {
            try { context.assets.open("DBTP.json").use { input -> archivo.outputStream().use { output -> input.copyTo(output) } } }
            catch (_: Exception) { archivo.writeText("[]") }
        }
    }
    fun cargar(): MutableList<Usuario> {
        return try {
            val arr = JSONArray(archivo.readText())
            MutableList(arr.length()) { i ->
                val a = arr.getJSONArray(i)
                val hist = mutableListOf<Registro>()
                val h = a.optJSONArray(1) ?: JSONArray()
                for (j in 0 until h.length()) {
                    val r = h.getJSONArray(j); hist += Registro(r.optString(0), r.optString(1))
                }
                val meses = linkedMapOf<String, MesGuardado>()
                val obj = a.optJSONObject(2) ?: JSONObject()
                obj.keys().forEach { k ->
                    val v = obj.optJSONObject(k) ?: JSONObject()
                    meses[k] = MesGuardado(v.optString("tiempo", "0.00"), v.optInt("estudios"))
                }
                Usuario(a.optString(0), hist, meses,
                    if (a.isNull(3)) null else a.optString(3),
                    a.optString(4, "automatico"), a.optInt(5, 1), a.optInt(6, 0))
            }
        } catch (_: Exception) { mutableListOf() }
    }
    fun guardar(lista: List<Usuario>) {
        val arr = JSONArray()
        lista.forEach { u ->
            val hist = JSONArray()
            u.historial.forEach { hist.put(JSONArray().put(it.fecha).put(it.tiempo)) }
            val meses = JSONObject()
            u.mensual.forEach { (k, v) -> meses.put(k, JSONObject().put("tiempo", v.tiempo).put("estudios", v.estudios)) }
            arr.put(JSONArray().put(u.nombre).put(hist).put(meses)
                .put(u.mesActual ?: JSONObject.NULL).put(u.modo).put(u.diaReinicio).put(u.cursos))
        }
        archivo.writeText(arr.toString())
    }
    fun guardar(u: Usuario) {
        val lista = cargar()
        val i = lista.indexOfFirst { it.nombre == u.nombre }
        if (i >= 0) lista[i] = u else lista += u
        guardar(lista)
    }
    private fun escalaInicial(): Float = try {
        context.assets.open("configuracion.json").bufferedReader().use {
            JSONObject(it.readText()).optDouble("escala_texto", 1.0).toFloat()
        }.coerceIn(0.85f, 1.3f)
    } catch (_: Exception) { 1f }

    fun escala() = prefs.getFloat("escala", escalaInicial())
    fun escala(valor: Float) { prefs.edit().putFloat("escala", valor).apply() }
    fun nombreRespaldo() = "DBTP_respaldo_${LocalDate.now()}.json"
    fun leerDatosParaRespaldo(): String = archivo.readText()
    fun tieneUsuarios(): Boolean = cargar().isNotEmpty()
}

