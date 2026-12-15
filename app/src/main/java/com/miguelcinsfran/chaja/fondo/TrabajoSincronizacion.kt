package com.miguelcinsfran.chaja.fondo

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.miguelcinsfran.chaja.ChajaApp
import kotlinx.coroutines.CancellationException

class TrabajoSincronizacion(
    contexto: Context,
    parametros: WorkerParameters
) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        val aplicacion = applicationContext as? ChajaApp ?: return Result.failure()
        return try {
            when (aplicacion.contenedor.servicio.ejecutar()) {
                is ResultadoServicio.Exito -> Result.success()
                is ResultadoServicio.Error -> Result.retry()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
