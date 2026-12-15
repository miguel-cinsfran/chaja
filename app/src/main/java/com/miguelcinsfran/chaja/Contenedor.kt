package com.miguelcinsfran.chaja

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import com.miguelcinsfran.chaja.ajustes.RepositorioAjustes
import com.miguelcinsfran.chaja.aviso.PublicadorAvisos
import com.miguelcinsfran.chaja.fondo.ServicioAvisos
import com.miguelcinsfran.chaja.fondo.Sincronizador
import com.miguelcinsfran.chaja.registro.BaseDatos
import com.miguelcinsfran.chaja.registro.RepositorioAvisos
import java.io.File

class Contenedor(contexto: Context) {

    private val contextoAplicacion = contexto.applicationContext

    private val baseDatos = Room.databaseBuilder(
        contextoAplicacion,
        BaseDatos::class.java,
        "chaja.db"
    ).build()

    private val repositorioAvisos = RepositorioAvisos(baseDatos)

    private val almacen = PreferenceDataStoreFactory.create(
        produceFile = { File(contextoAplicacion.filesDir, "ajustes.preferences_pb") }
    )

    private val repositorioAjustes = RepositorioAjustes(almacen)

    private val sincronizador = Sincronizador(repositorioAvisos, repositorioAjustes)

    private val publicador = PublicadorAvisos(contextoAplicacion, repositorioAvisos)

    val servicio: ServicioAvisos = ServicioAvisos(
        sincronizador,
        repositorioAjustes,
        publicador
    )
}
