package com.miguelcinsfran.chaja.fondo

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ProgramacionTrabajo {

    fun programar(contexto: Context) {
        val restricciones = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val solicitud = PeriodicWorkRequestBuilder<TrabajoSincronizacion>(15, TimeUnit.MINUTES)
            .setConstraints(restricciones)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(contexto.applicationContext).enqueueUniquePeriodicWork(
            "sincronizacion-avisos",
            ExistingPeriodicWorkPolicy.KEEP,
            solicitud
        )
    }
}
