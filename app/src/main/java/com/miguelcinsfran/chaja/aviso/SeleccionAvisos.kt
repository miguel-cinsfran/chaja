package com.miguelcinsfran.chaja.aviso

import com.miguelcinsfran.chaja.registro.Aviso
import com.miguelcinsfran.chaja.registro.EstadoAviso
import com.miguelcinsfran.chaja.registro.ResultadoConciliacion

object SeleccionAvisos {

    fun nuevosParaDepartamentos(
        resultado: ResultadoConciliacion,
        departamentosElegidos: Set<String>
    ): List<Aviso> {
        return resultado.avisos.filter { aviso ->
            aviso.estado == EstadoAviso.NUEVO &&
                aviso.ultimaVezNotificado == null &&
                aviso.departamentos.any { it in departamentosElegidos }
        }
    }
}
