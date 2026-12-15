package com.miguelcinsfran.chaja

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.miguelcinsfran.chaja.ajustes.RepositorioAjustes
import com.miguelcinsfran.chaja.fondo.ResultadoSincronizacion
import com.miguelcinsfran.chaja.fondo.Sincronizador
import com.miguelcinsfran.chaja.ingesta.AvisoDmh
import com.miguelcinsfran.chaja.ingesta.ErrorDescargaDmh
import com.miguelcinsfran.chaja.ingesta.ErrorFormatoDmh
import com.miguelcinsfran.chaja.ingesta.ParserDmh
import com.miguelcinsfran.chaja.registro.BaseDatos
import com.miguelcinsfran.chaja.registro.EstadoAviso
import com.miguelcinsfran.chaja.registro.RepositorioAvisos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException

class SincronizadorTest {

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
    fun exitoConLaMuestraRealLlamaUnaSolaVezGuardaRegistraRevisionYDevuelveExito() = runBlocking {
        val aviso = avisoMuestra()
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        var llamadas = 0
        val sincronizador = crearSincronizador {
            llamadas++
            aviso
        }

        val resultado = sincronizador.sincronizar(ahora)

        assertEquals(1, llamadas)
        assertTrue(resultado is ResultadoSincronizacion.Exito)
        val exito = resultado as ResultadoSincronizacion.Exito
        assertEquals(1, exito.conciliacion.avisos.size)
        val guardado = exito.conciliacion.avisos.single()
        assertEquals(listOf(guardado.clave), exito.conciliacion.clavesNuevas)
        assertEquals(EstadoAviso.NUEVO, guardado.estado)
        assertEquals(aviso.fenomeno, guardado.fenomeno)
        assertEquals(aviso.fechaEmision, guardado.fechaEmision)
        assertEquals(aviso.zonaCobertura, guardado.zonaCobertura)
        assertEquals(aviso.departamentos, guardado.departamentos)
        assertEquals(aviso.texto, guardado.texto)
        assertEquals(ahora, guardado.primeraVezVisto)
        assertEquals(ahora, guardado.ultimaVezVisto)
        assertEquals(exito.conciliacion.avisos, repositorioAvisos.todos())

        val ajustes = repositorioAjustes.leer()
        assertEquals(ahora, ajustes.ultimaRevision)
        assertNull(ajustes.ultimoError)
    }

    @Test
    fun errorDeDescargaRegistraDescargaDevuelveErrorYConservaLosAvisos() = runBlocking {
        val aviso = avisoMuestra()
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        crearSincronizador { aviso }.sincronizar(ahora1)
        val avisosAntes = repositorioAvisos.todos()
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")
        val causa = ErrorDescargaDmh(codigoHttp = 500)

        val resultado = crearSincronizador { throw causa }.sincronizar(ahora2)

        assertTrue(resultado is ResultadoSincronizacion.Error)
        val error = resultado as ResultadoSincronizacion.Error
        assertEquals("descarga", error.codigo)
        assertSame(causa, error.causa)
        assertEquals(avisosAntes, repositorioAvisos.todos())

        val ajustes = repositorioAjustes.leer()
        assertEquals(ahora2, ajustes.ultimaRevision)
        assertEquals("descarga", ajustes.ultimoError)
    }

    @Test
    fun errorDeFormatoRegistraFormatoDevuelveErrorYConservaLosAvisos() = runBlocking {
        val aviso = avisoMuestra()
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        crearSincronizador { aviso }.sincronizar(ahora1)
        val avisosAntes = repositorioAvisos.todos()
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")
        val causa = ErrorFormatoDmh("La página de avisos está vacía.")

        val resultado = crearSincronizador { throw causa }.sincronizar(ahora2)

        assertTrue(resultado is ResultadoSincronizacion.Error)
        val error = resultado as ResultadoSincronizacion.Error
        assertEquals("formato", error.codigo)
        assertSame(causa, error.causa)
        assertEquals(avisosAntes, repositorioAvisos.todos())

        val ajustes = repositorioAjustes.leer()
        assertEquals(ahora2, ajustes.ultimaRevision)
        assertEquals("formato", ajustes.ultimoError)
    }

    @Test
    fun errorDesconocidoSePropagaSinConvertirseEnErrorDeResultado() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        val causa = IllegalStateException("Falla inesperada.")
        var atrapada: Throwable? = null

        try {
            crearSincronizador { throw causa }.sincronizar(ahora)
        } catch (e: IllegalStateException) {
            atrapada = e
        }

        assertSame(causa, atrapada)
        assertTrue(repositorioAvisos.todos().isEmpty())
        assertNull(repositorioAjustes.leer().ultimaRevision)
    }

    @Test
    fun cancelacionSePropagaSinAtraparse() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        val causa = CancellationException("Cancelada.")
        var atrapada: Throwable? = null

        try {
            crearSincronizador { throw causa }.sincronizar(ahora)
        } catch (e: CancellationException) {
            atrapada = e
        }

        assertSame(causa, atrapada)
        assertTrue(repositorioAvisos.todos().isEmpty())
        assertNull(repositorioAjustes.leer().ultimaRevision)
    }

    @Test
    fun recuperacionDespuesDeUnErrorReemplazaLaRevisionLimpiaElErrorYConservaLoGuardado() = runBlocking {
        val aviso = avisoMuestra()
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")
        val ahora3 = Instant.parse("2026-12-15T16:00:00Z")
        crearSincronizador { aviso }.sincronizar(ahora1)
        val claveGuardada = repositorioAvisos.todos().single().clave

        crearSincronizador { throw ErrorDescargaDmh() }.sincronizar(ahora2)
        assertEquals("descarga", repositorioAjustes.leer().ultimoError)

        val resultado = crearSincronizador { aviso }.sincronizar(ahora3)

        assertTrue(resultado is ResultadoSincronizacion.Exito)
        val todos = repositorioAvisos.todos()
        assertEquals(1, todos.size)
        assertEquals(claveGuardada, todos.single().clave)
        assertEquals(EstadoAviso.NUEVO, todos.single().estado)

        val ajustes = repositorioAjustes.leer()
        assertEquals(ahora3, ajustes.ultimaRevision)
        assertNull(ajustes.ultimoError)
    }

    @Test
    fun segundaEjecucionCorrectaNoDuplicaFilasNiClavesNuevas() = runBlocking {
        val aviso = avisoMuestra()
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")
        var llamadas = 0
        val sincronizador = crearSincronizador {
            llamadas++
            aviso
        }

        val primero = sincronizador.sincronizar(ahora1)
        val segundo = sincronizador.sincronizar(ahora2)

        assertEquals(2, llamadas)
        assertTrue(primero is ResultadoSincronizacion.Exito)
        assertTrue(segundo is ResultadoSincronizacion.Exito)
        val exitoPrimero = primero as ResultadoSincronizacion.Exito
        val exitoSegundo = segundo as ResultadoSincronizacion.Exito
        assertEquals(1, exitoPrimero.conciliacion.clavesNuevas.size)
        assertTrue(exitoSegundo.conciliacion.clavesNuevas.isEmpty())

        val todos = repositorioAvisos.todos()
        assertEquals(1, todos.size)
        assertEquals(exitoPrimero.conciliacion.avisos.single().clave, todos.single().clave)
        assertEquals(ahora1, todos.single().primeraVezVisto)
        assertEquals(ahora2, todos.single().ultimaVezVisto)

        val ajustes = repositorioAjustes.leer()
        assertEquals(ahora2, ajustes.ultimaRevision)
        assertNull(ajustes.ultimoError)
    }

    @Test
    fun sinAvisoVigenteConUnActivoPrevioLoFinalizaRegistraLaRevisionSinErrorYDevuelveExito() = runBlocking {
        val aviso = avisoMuestra()
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        crearSincronizador { aviso }.sincronizar(ahora1)
        assertEquals(EstadoAviso.NUEVO, repositorioAvisos.todos().single().estado)
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")

        val resultado = crearSincronizador { null }.sincronizar(ahora2)

        assertTrue(resultado is ResultadoSincronizacion.Exito)
        val exito = resultado as ResultadoSincronizacion.Exito
        assertTrue(exito.conciliacion.clavesNuevas.isEmpty())
        val todos = repositorioAvisos.todos()
        assertEquals(1, todos.size)
        assertEquals(EstadoAviso.FINALIZADO, todos.single().estado)
        assertEquals(exito.conciliacion.avisos, todos)

        val ajustes = repositorioAjustes.leer()
        assertEquals(ahora2, ajustes.ultimaRevision)
        assertNull(ajustes.ultimoError)
    }

    @Test
    fun sinAvisoVigenteYSinPreviosDejaLaBaseVaciaRegistraLaRevisionSinErrorYDevuelveExito() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")

        val resultado = crearSincronizador { null }.sincronizar(ahora)

        assertTrue(resultado is ResultadoSincronizacion.Exito)
        val exito = resultado as ResultadoSincronizacion.Exito
        assertTrue(exito.conciliacion.clavesNuevas.isEmpty())
        assertTrue(exito.conciliacion.avisos.isEmpty())
        assertTrue(repositorioAvisos.todos().isEmpty())

        val ajustes = repositorioAjustes.leer()
        assertEquals(ahora, ajustes.ultimaRevision)
        assertNull(ajustes.ultimoError)
    }

    private fun crearSincronizador(obtenerAviso: suspend () -> AvisoDmh?): Sincronizador {
        return Sincronizador(repositorioAvisos, repositorioAjustes, obtenerAviso)
    }

    private fun avisoMuestra(): AvisoDmh {
        val html = javaClass.getResourceAsStream("/dmh/avisos-2026-12-15.html")!!.readBytes()
            .toString(Charsets.UTF_8)
        return ParserDmh.parsear(html)
    }
}
