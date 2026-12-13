package com.zabletmist.gestortiempo.data

/**
 * Guarda de forma temporal las revisitas borradas, con todo su historial, mientras el Snackbar
 * ofrece «Deshacer». Una entrada por revisita: borrar otra no pisa a la primera.
 * Solo guarda datos en memoria; el ViewModel se encarga de serializar el acceso con el borrado.
 */
class PapeleraRevisitas {
    class Eliminada(val revisita: Revisita, val visitas: List<Visita>)

    private val entradas = LinkedHashMap<Long, Eliminada>()

    @Synchronized
    fun guardar(revisita: Revisita, visitas: List<Visita>) {
        entradas[revisita.id] = Eliminada(revisita, visitas)
    }

    @Synchronized
    fun obtener(id: Long): Eliminada? = entradas[id]

    /** Olvida lo guardado (el borrado ya no se puede deshacer). */
    @Synchronized
    fun descartar(id: Long) {
        entradas.remove(id)
    }

    @Synchronized
    fun limpiar() {
        entradas.clear()
    }

    @get:Synchronized
    val cantidad: Int get() = entradas.size
}
