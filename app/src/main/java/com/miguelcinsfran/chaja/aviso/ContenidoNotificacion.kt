package com.miguelcinsfran.chaja.aviso

import com.miguelcinsfran.chaja.registro.Aviso

data class PlantillasNotificacion(
    val titulo: String,
    val cuerpo: String,
    val etiquetaNuevo: String
)

data class ContenidoNotificacion(
    val titulo: String,
    val cuerpo: String
)

object CompositorNotificacion {

    fun construir(aviso: Aviso, plantillas: PlantillasNotificacion): ContenidoNotificacion {
        val departamentos = aviso.departamentos.joinToString(", ")
        return ContenidoNotificacion(
            titulo = plantillas.titulo.format(aviso.fenomeno),
            cuerpo = plantillas.cuerpo.format(departamentos, plantillas.etiquetaNuevo, aviso.texto)
        )
    }
}
