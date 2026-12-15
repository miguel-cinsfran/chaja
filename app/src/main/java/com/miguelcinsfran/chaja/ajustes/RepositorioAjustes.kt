package com.miguelcinsfran.chaja.ajustes

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.miguelcinsfran.chaja.LugaresParaguay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant

class RepositorioAjustes(private val almacen: DataStore<Preferences>) {

    val ajustes: Flow<Ajustes> = almacen.data.map { aAjustes(it) }

    suspend fun leer(): Ajustes = ajustes.first()

    suspend fun guardarDepartamentos(departamentos: Set<String>) {
        require(departamentos.all { it in LugaresParaguay.todos }) {
            "Hay un departamento que no está en la lista de lugares."
        }
        almacen.edit { it[CLAVE_DEPARTAMENTOS] = departamentos }
    }

    suspend fun guardarIntervalo(minutos: Int) {
        require(minutos >= 15) {
            "El intervalo debe ser de 15 minutos o más."
        }
        almacen.edit { it[CLAVE_INTERVALO] = minutos }
    }

    suspend fun registrarRevision(ahora: Instant, error: String? = null) {
        almacen.edit { preferencias ->
            preferencias[CLAVE_REVISION] = ahora.toEpochMilli()
            if (error == null) {
                preferencias.remove(CLAVE_ERROR)
            } else {
                preferencias[CLAVE_ERROR] = error
            }
        }
    }

    private fun aAjustes(preferencias: Preferences): Ajustes {
        val guardados = preferencias[CLAVE_DEPARTAMENTOS] ?: emptySet()
        return Ajustes(
            departamentos = LugaresParaguay.todos.filter { it in guardados },
            intervaloMinutos = preferencias[CLAVE_INTERVALO] ?: 15,
            ultimaRevision = preferencias[CLAVE_REVISION]?.let { Instant.ofEpochMilli(it) },
            ultimoError = preferencias[CLAVE_ERROR]
        )
    }

    private companion object {
        val CLAVE_DEPARTAMENTOS = stringSetPreferencesKey("departamentos")
        val CLAVE_INTERVALO = intPreferencesKey("intervalo_minutos")
        val CLAVE_REVISION = longPreferencesKey("ultima_revision")
        val CLAVE_ERROR = stringPreferencesKey("ultimo_error")
    }
}
