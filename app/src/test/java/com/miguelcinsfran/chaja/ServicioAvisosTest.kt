package com.miguelcinsfran.chaja

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.miguelcinsfran.chaja.ajustes.RepositorioAjustes
import com.miguelcinsfran.chaja.aviso.Notificador
import com.miguelcinsfran.chaja.fondo.ResultadoServicio
import com.miguelcinsfran.chaja.fondo.ServicioAvisos
import com.miguelcinsfran.chaja.fondo.Sincronizador
import com.miguelcinsfran.chaja.ingesta.AvisoDmh
import com.miguelcinsfran.chaja.ingesta.ErrorDescargaDmh
import com.miguelcinsfran.chaja.registro.Aviso
import com.miguelcinsfran.chaja.registro.BaseDatos
import com.miguelcinsfran.chaja.registro.RepositorioAvisos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.Instant

class ServicioAvisosTest {

    private lateinit var base: BaseDatos
    private lateinit var repositorioAvisos: RepositorioAvisos
    private lateinit var archivo: File
    private lateinit var alcance: CoroutineScope
    private lateinit var almacen: DataStore<Preferences>
    private lateinit var repositorioAjustes: RepositorioAjustes

    @Before
    fun antes() {
        base = Room.inMemoryDatabaseBuilder<BaseDatos>()
            .setDriver(BundledSQLiteDriver())
            .build()
        repositorioAvisos = RepositorioAvisos(base)
        archivo = File.createTempFile("chaja-ajustes", ".preferences_pb")
        archivo.delete()
        alcance = CoroutineScope(Dispatchers.IO + SupervisorJob())
        almacen = PreferenceDataStoreFactory.create(
            scope = alcance,
            produceFile = { archivo }
        )
        repositorioAjustes = RepositorioAjustes(almacen)
    }

    @After
    fun despues() {
        alcance.cancel()
        base.close()
        archivo.delete()
    }

    @Test
    fun sincronizacionCorrectaConDepartamentoElegidoLlamaUnaVezAlNotificador() = runBlocking {
        repositorioAjustes.guardarDepartamentos(setOf("Central"))
        val notificador = NotificadorFalso(repositorioAvisos, marcar = true)
        val servicio = crearServicio({ avisoCentral() }, notificador)
        val ahora = Instant.parse("2026-12-15T14:00:00Z")

        val resultado = servicio.ejecutar(ahora)

        assertEquals(ResultadoServicio.Exito(1), resultado)
        assertEquals(1, notificador.llamadas.size)
        assertEquals(1, notificador.llamadas.single().size)
        assertEquals(listOf("Central"), notificador.llamadas.single().single().departamentos)
        assertEquals(
            notificador.llamadas.single().single().clave,
            repositorioAvisos.todos().single().clave
        )
        assertEquals(ahora, repositorioAvisos.todos().single().ultimaVezNotificado)
    }

    @Test
    fun sinDepartamentosNoPublica() = runBlocking {
        val notificador = NotificadorFalso(repositorioAvisos, marcar = true)
        val servicio = crearServicio({ avisoCentral() }, notificador)
        val ahora = Instant.parse("2026-12-15T14:00:00Z")

        val resultado = servicio.ejecutar(ahora)

        assertEquals(ResultadoServicio.Exito(0), resultado)
        assertTrue(notificador.llamadas.isEmpty())
        assertEquals(1, repositorioAvisos.todos().size)
    }

    @Test
    fun errorDeDescargaDevuelveErrorYNoPublica() = runBlocking {
        repositorioAjustes.guardarDepartamentos(setOf("Central"))
        val notificador = NotificadorFalso(repositorioAvisos, marcar = true)
        val servicio = crearServicio({ throw ErrorDescargaDmh() }, notificador)
        val ahora = Instant.parse("2026-12-15T14:00:00Z")

        val resultado = servicio.ejecutar(ahora)

        assertEquals(ResultadoServicio.Error("descarga"), resultado)
        assertTrue(notificador.llamadas.isEmpty())
        assertTrue(repositorioAvisos.todos().isEmpty())
    }

    @Test
    fun dosEjecucionesConNotificadorQueMarcaSoloLlamaUnaVez() = runBlocking {
        repositorioAjustes.guardarDepartamentos(setOf("Central"))
        val notificador = NotificadorFalso(repositorioAvisos, marcar = true)
        val servicio = crearServicio({ avisoCentral() }, notificador)
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")

        val primero = servicio.ejecutar(ahora1)
        val segundo = servicio.ejecutar(ahora2)

        assertEquals(ResultadoServicio.Exito(1), primero)
        assertEquals(ResultadoServicio.Exito(0), segundo)
        assertEquals(1, notificador.llamadas.size)
        assertEquals(ahora1, repositorioAvisos.todos().single().ultimaVezNotificado)
    }

    @Test
    fun dosEjecucionesConNotificadorQueDevuelveCeroSinMarcarVuelveASeleccionarElMismoAviso() =
        runBlocking {
            repositorioAjustes.guardarDepartamentos(setOf("Central"))
            val notificador = NotificadorFalso(repositorioAvisos, marcar = false)
            val servicio = crearServicio({ avisoCentral() }, notificador)
            val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
            val ahora2 = Instant.parse("2026-12-15T15:00:00Z")

            val primero = servicio.ejecutar(ahora1)
            val segundo = servicio.ejecutar(ahora2)

            assertEquals(ResultadoServicio.Exito(0), primero)
            assertEquals(ResultadoServicio.Exito(0), segundo)
            assertEquals(2, notificador.llamadas.size)
            assertEquals(
                notificador.llamadas[0].single().clave,
                notificador.llamadas[1].single().clave
            )
            assertEquals(null, repositorioAvisos.todos().single().ultimaVezNotificado)
        }

    @Test
    fun laDescargaNoSeEjecutaEnElHiloQueLlama() = runBlocking {
        repositorioAjustes.guardarDepartamentos(setOf("Central"))
        val hiloLlamador = Thread.currentThread()
        var hiloDeDescarga: Thread? = null
        val servicio = crearServicio({
            hiloDeDescarga = Thread.currentThread()
            avisoCentral()
        }, NotificadorFalso(repositorioAvisos, marcar = true))

        val resultado = servicio.ejecutar(Instant.parse("2026-12-15T14:00:00Z"))

        assertEquals(ResultadoServicio.Exito(1), resultado)
        assertTrue("La descarga no se ejecutó.", hiloDeDescarga != null)
        assertTrue(
            "La descarga corrió en el hilo que llama.",
            hiloDeDescarga !== hiloLlamador
        )
    }

    private fun crearServicio(
        obtenerAviso: suspend () -> AvisoDmh,
        notificador: Notificador
    ): ServicioAvisos {
        val sincronizador = Sincronizador(repositorioAvisos, repositorioAjustes, obtenerAviso)
        return ServicioAvisos(sincronizador, repositorioAjustes, notificador)
    }

    private fun avisoCentral(): AvisoDmh {
        return AvisoDmh(
            fenomeno = "Lluvias intensas.",
            fechaEmision = Instant.parse("2026-12-15T13:34:07Z"),
            zonaCobertura = "Norte.",
            departamentos = listOf("Central"),
            texto = "Celdas de tormentas."
        )
    }

    private class NotificadorFalso(
        private val repositorio: RepositorioAvisos,
        private val marcar: Boolean
    ) : Notificador {

        val llamadas = mutableListOf<List<Aviso>>()

        override suspend fun publicar(avisos: List<Aviso>, ahora: Instant): Int {
            llamadas.add(avisos)
            if (!marcar) return 0
            return repositorio.marcarNotificadas(avisos.map { it.clave }, ahora)
        }
    }
}
