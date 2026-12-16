package com.miguelcinsfran.chaja.fondo

import com.miguelcinsfran.chaja.ajustes.RepositorioAjustes
import com.miguelcinsfran.chaja.aviso.Notificador
import com.miguelcinsfran.chaja.aviso.SeleccionAvisos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

sealed interface ResultadoServicio {

    data class Exito(val publicados: Int) : ResultadoServicio

    data class Error(val codigo: String) : ResultadoServicio
}

class ServicioAvisos(
    private val sincronizador: Sincronizador,
    private val repositorioAjustes: RepositorioAjustes,
    private val notificador: Notificador
) {

    suspend fun ejecutar(ahora: Instant = Instant.now()): ResultadoServicio {
        val resultado = withContext(Dispatchers.IO) {
            sincronizador.sincronizar(ahora)
        }
        if (resultado is ResultadoSincronizacion.Error) {
            return ResultadoServicio.Error(resultado.codigo)
        }
        val conciliacion = (resultado as ResultadoSincronizacion.Exito).conciliacion
        val ajustes = repositorioAjustes.leer()
        val departamentosElegidos = ajustes.departamentos.toSet()
        val seleccion = SeleccionAvisos.nuevosParaDepartamentos(
            conciliacion,
            departamentosElegidos
        )
        if (seleccion.isEmpty()) return ResultadoServicio.Exito(0)
        val publicados = notificador.publicar(seleccion, ahora)
        return ResultadoServicio.Exito(publicados)
    }
}
