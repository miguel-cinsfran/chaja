package com.miguelcinsfran.chaja

import android.app.Application
import com.miguelcinsfran.chaja.fondo.ProgramacionTrabajo

class ChajaApp : Application() {

    lateinit var contenedor: Contenedor

    override fun onCreate() {
        super.onCreate()
        contenedor = Contenedor(applicationContext)
        ProgramacionTrabajo.programar(this)
    }
}
