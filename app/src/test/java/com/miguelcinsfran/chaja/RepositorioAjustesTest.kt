package com.miguelcinsfran.chaja

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.miguelcinsfran.chaja.ajustes.Ajustes
import com.miguelcinsfran.chaja.ajustes.RepositorioAjustes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.Instant

class RepositorioAjustesTest {

    private lateinit var archivo: File
    private lateinit var alcance: CoroutineScope
    private lateinit var almacen: DataStore<Preferences>
    private lateinit var repositorio: RepositorioAjustes

    @Before
    fun antes() {
        archivo = File.createTempFile("chaja-ajustes", ".preferences_pb")
        archivo.delete()
        alcance = CoroutineScope(Dispatchers.IO + SupervisorJob())
        almacen = PreferenceDataStoreFactory.create(
            scope = alcance,
            produceFile = { archivo }
        )
        repositorio = RepositorioAjustes(almacen)
    }

    @After
    fun despues() {
        alcance.cancel()
        archivo.delete()
    }

    @Test
    fun sinDatosGuardadosDevuelveValoresPorDefecto() = runBlocking {
        val ajustes = repositorio.leer()

        assertEquals(emptyList<String>(), ajustes.departamentos)
        assertEquals(15, ajustes.intervaloMinutos)
        assertNull(ajustes.ultimaRevision)
        assertNull(ajustes.ultimoError)
        assertEquals(Ajustes(), ajustes)
        assertEquals(Ajustes(), repositorio.ajustes.first())
    }

    @Test
    fun guardarYLeerDepartamentosDevuelveElOrdenCanonicoSinDuplicadosYConTildes() = runBlocking {
        val clave = stringSetPreferencesKey("departamentos")
        almacen.edit {
            it[clave] = setOf("Ñeembucú", "Lugar Borrado", "Concepción", "Asunción (capital)")
        }

        val leidos = repositorio.leer()
        assertEquals(
            listOf("Asunción (capital)", "Concepción", "Ñeembucú"),
            leidos.departamentos
        )

        repositorio.guardarDepartamentos(
            setOf("Ñeembucú", "Concepción", "Asunción (capital)", "Guairá", "Boquerón")
        )

        assertEquals(
            listOf("Asunción (capital)", "Boquerón", "Concepción", "Guairá", "Ñeembucú"),
            repositorio.leer().departamentos
        )
    }

    @Test
    fun departamentoDesconocidoLanzaIllegalArgumentExceptionYNoEscribeNada() = runBlocking {
        repositorio.guardarDepartamentos(setOf("Central"))

        try {
            repositorio.guardarDepartamentos(setOf("Central", "Departamento Inexistente"))
            fail("Un departamento desconocido debió lanzar IllegalArgumentException.")
        } catch (esperada: IllegalArgumentException) {
            // Esperada: el rechazo no escribe nada.
        }

        assertEquals(listOf("Central"), repositorio.leer().departamentos)
    }

    @Test
    fun intervaloValidoSeGuardaEInvalidoLanzaIllegalArgumentExceptionSinEscribir() = runBlocking {
        repositorio.guardarIntervalo(30)
        assertEquals(30, repositorio.leer().intervaloMinutos)

        repositorio.guardarIntervalo(15)
        assertEquals(15, repositorio.leer().intervaloMinutos)

        try {
            repositorio.guardarIntervalo(14)
            fail("Un intervalo menor que 15 debió lanzar IllegalArgumentException.")
        } catch (esperada: IllegalArgumentException) {
            // Esperada: el rechazo no escribe nada.
        }

        assertEquals(15, repositorio.leer().intervaloMinutos)
    }

    @Test
    fun revisionConErrorQuedaGuardadaYUnaPosteriorSinErrorLimpiaElError() = runBlocking {
        val primera = Instant.parse("2026-12-15T14:00:00.123Z")
        val segunda = Instant.parse("2026-12-15T15:30:00.456Z")
        val tercera = Instant.parse("2026-12-15T16:45:00.789Z")

        repositorio.registrarRevision(primera, "Sin conexión con la DMH.")

        var ajustes = repositorio.leer()
        assertEquals(primera, ajustes.ultimaRevision)
        assertEquals("Sin conexión con la DMH.", ajustes.ultimoError)

        repositorio.registrarRevision(segunda)

        ajustes = repositorio.leer()
        assertEquals(segunda, ajustes.ultimaRevision)
        assertNull(ajustes.ultimoError)

        repositorio.registrarRevision(tercera, "Respuesta inválida de la DMH.")

        ajustes = repositorio.leer()
        assertEquals(tercera, ajustes.ultimaRevision)
        assertEquals("Respuesta inválida de la DMH.", ajustes.ultimoError)
    }
}
