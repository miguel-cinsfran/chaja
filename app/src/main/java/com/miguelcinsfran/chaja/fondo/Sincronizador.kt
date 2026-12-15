package com.miguelcinsfran.chaja.fondo

import com.miguelcinsfran.chaja.ajustes.RepositorioAjustes
import com.miguelcinsfran.chaja.ingesta.AvisoDmh
import com.miguelcinsfran.chaja.ingesta.ErrorDescargaDmh
import com.miguelcinsfran.chaja.ingesta.ErrorFormatoDmh
import com.miguelcinsfran.chaja.ingesta.FuenteDmh
import com.miguelcinsfran.chaja.registro.RepositorioAvisos
import com.miguelcinsfran.chaja.registro.ResultadoConciliacion
import java.time.Instant

sealed interface ResultadoSincronizacion {

    data class Exito(val conciliacion: ResultadoConciliacion) : ResultadoSincronizacion

    data class Error(val codigo: String, val causa: Throwable? = null) : ResultadoSincronizacion
}

class Sincronizador(
    private val repositorioAvisos: RepositorioAvisos,
    private val repositorioAjustes: RepositorioAjustes,
    private val obtenerAviso: suspend () -> AvisoDmh? = { FuenteDmh.obtener() }
) {

    suspend fun sincronizar(ahora: Instant = Instant.now()): ResultadoSincronizacion {
        val aviso = try {
            obtenerAviso()
        } catch (e: ErrorDescargaDmh) {
            repositorioAjustes.registrarRevision(ahora, error = "descarga")
            return ResultadoSincronizacion.Error("descarga", e)
        } catch (e: ErrorFormatoDmh) {
            repositorioAjustes.registrarRevision(ahora, error = "formato")
            return ResultadoSincronizacion.Error("formato", e)
        }
        val conciliacion = repositorioAvisos.sincronizar(
            if (aviso == null) emptyList() else listOf(aviso),
            ahora
        )
        repositorioAjustes.registrarRevision(ahora, error = null)
        return ResultadoSincronizacion.Exito(conciliacion)
    }
}
