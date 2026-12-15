package com.miguelcinsfran.chaja.aviso

import com.miguelcinsfran.chaja.registro.Aviso
import com.miguelcinsfran.chaja.registro.EstadoAviso
import com.miguelcinsfran.chaja.registro.ResultadoConciliacion

object SeleccionAvisos {

    fun nuevosParaDepartamentos(
        resultado: ResultadoConciliacion,
        departamentosElegidos: Set<String>
    ): List<Aviso> {
        val clavesNuevas = resultado.clavesNuevas.toSet()
        return resultado.avisos.filter { aviso ->
            aviso.clave in clavesNuevas &&
                aviso.estado == EstadoAviso.NUEVO &&
                aviso.departamentos.any { it in departamentosElegidos }
        }
    }
}
