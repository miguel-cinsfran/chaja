package com.miguelcinsfran.chaja

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.miguelcinsfran.chaja.ingesta.AvisoDmh
import com.miguelcinsfran.chaja.ingesta.ParserDmh
import com.miguelcinsfran.chaja.registro.AvisoEntity
import com.miguelcinsfran.chaja.registro.BaseDatos
import com.miguelcinsfran.chaja.registro.EstadoAviso
import com.miguelcinsfran.chaja.registro.RepositorioAvisos
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

class RepositorioAvisosTest {

    private lateinit var base: BaseDatos
    private lateinit var repositorio: RepositorioAvisos

    @Before
    fun antes() {
        base = Room.inMemoryDatabaseBuilder<BaseDatos>()
            .setDriver(BundledSQLiteDriver())
            .build()
        repositorio = RepositorioAvisos(base)
    }

    @After
    fun despues() {
        base.close()
    }

    @Test
    fun avisoNuevoDeLaMuestraRealSeGuardaYTodosLoDevuelveSinPerdidas() = runBlocking {
        val html = javaClass.getResourceAsStream("/dmh/avisos-2026-12-15.html")!!.readBytes()
            .toString(Charsets.UTF_8)
        val entrante = ParserDmh.parsear(html)
        val ahora = Instant.parse("2026-12-15T14:00:00Z")

        val resultado = repositorio.sincronizar(listOf(entrante), ahora)

        assertEquals(1, resultado.avisos.size)
        val aviso = resultado.avisos.single()
        assertEquals(EstadoAviso.NUEVO, aviso.estado)
        assertEquals(listOf(aviso.clave), resultado.clavesNuevas)
        assertEquals(ahora, aviso.primeraVezVisto)
        assertEquals(ahora, aviso.ultimaVezVisto)
        assertNull(aviso.identificadorOficial)
        assertNull(aviso.ultimaVezNotificado)
        assertNull(aviso.vigenciaFin)
        assertEquals(entrante.fechaEmision, aviso.fechaEmision)
        assertEquals(entrante.departamentos, aviso.departamentos)

        val todos = repositorio.todos()
        assertEquals(resultado.avisos, todos)
    }

    @Test
    fun segundaLecturaIgualConservaClaveHuellaYEstadoSinDuplicarLaFila() = runBlocking {
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")
        val ahora3 = Instant.parse("2026-12-15T16:00:00Z")
        val primero = repositorio.sincronizar(listOf(entrante()), ahora1).avisos.single()

        val segundo = repositorio.sincronizar(listOf(entrante()), ahora2)
        val tercero = repositorio.sincronizar(listOf(entrante()), ahora3)

        assertTrue(segundo.clavesNuevas.isEmpty())
        assertTrue(tercero.clavesNuevas.isEmpty())
        val todos = repositorio.todos()
        assertEquals(1, todos.size)
        val aviso = todos.single()
        assertEquals(primero.clave, aviso.clave)
        assertEquals(primero.huella, aviso.huella)
        assertEquals(primero.estado, aviso.estado)
        assertEquals(ahora1, aviso.primeraVezVisto)
        assertEquals(ahora3, aviso.ultimaVezVisto)
    }

    @Test
    fun cambioDeContenidoConservaLaClaveCambiaLaHuellaYPasaAActualizado() = runBlocking {
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")
        val primero = repositorio.sincronizar(listOf(entrante()), ahora1).avisos.single()

        repositorio.sincronizar(
            listOf(entrante(texto = "Celdas de tormentas continúan por la tarde.")),
            ahora2
        )

        val todos = repositorio.todos()
        assertEquals(1, todos.size)
        val aviso = todos.single()
        assertEquals(primero.clave, aviso.clave)
        assertNotEquals(primero.huella, aviso.huella)
        assertEquals(EstadoAviso.ACTUALIZADO, aviso.estado)
        assertEquals("Celdas de tormentas continúan por la tarde.", aviso.texto)
        assertEquals(ahora1, aviso.primeraVezVisto)
        assertEquals(ahora2, aviso.ultimaVezVisto)
    }

    @Test
    fun activoAusentePasaAFinalizadoUnaSolaVezYNoSeBorraNiSeReabre() = runBlocking {
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T16:00:00Z")
        val ahora3 = Instant.parse("2026-12-15T17:00:00Z")
        val primero = repositorio.sincronizar(listOf(entrante()), ahora1).avisos.single()

        val finalizado = repositorio.sincronizar(emptyList(), ahora2)
        val otraVez = repositorio.sincronizar(emptyList(), ahora3)

        assertTrue(finalizado.clavesNuevas.isEmpty())
        assertTrue(otraVez.clavesNuevas.isEmpty())
        val todos = repositorio.todos()
        assertEquals(1, todos.size)
        val aviso = todos.single()
        assertEquals(primero.clave, aviso.clave)
        assertEquals(EstadoAviso.FINALIZADO, aviso.estado)
        assertEquals(ahora2, aviso.vigenciaFin)
        assertEquals(ahora1, aviso.ultimaVezVisto)
    }

    @Test
    fun losCamposOpcionalesLosDepartamentosYLosInstantesSeConservanSinPerdidas() = runBlocking {
        val fechaEmision = Instant.parse("2026-12-15T13:34:07.123Z")
        val primeraVezVisto = Instant.parse("2026-12-15T14:00:00.456Z")
        val ultimaVezNotificado = Instant.parse("2026-12-15T14:05:00.789Z")
        val ahora = Instant.parse("2026-12-15T15:00:00Z")
        base.avisoDao().guardar(
            listOf(
                AvisoEntity(
                    clave = "dmh-avisos:000000000000000000000001",
                    fuente = "dmh-avisos",
                    identificadorOficial = "DMH-2026-001",
                    fenomeno = "Lluvias intensas.",
                    zonaCobertura = "Norte.",
                    departamentos = "Amambay\nConcepción",
                    fechaEmision = fechaEmision.toEpochMilli(),
                    texto = "Celdas de tormentas.",
                    estado = EstadoAviso.NUEVO.name,
                    huella = "sha256:0000000000000000000000000000000000000000000000000000000000000000",
                    primeraVezVisto = primeraVezVisto.toEpochMilli(),
                    ultimaVezVisto = primeraVezVisto.toEpochMilli(),
                    ultimaVezNotificado = ultimaVezNotificado.toEpochMilli(),
                    vigenciaInicio = fechaEmision.toEpochMilli(),
                    vigenciaFin = null
                )
            )
        )

        repositorio.sincronizar(listOf(entrante(fechaEmision = fechaEmision)), ahora)

        val todos = repositorio.todos()
        assertEquals(1, todos.size)
        val aviso = todos.single()
        assertEquals("dmh-avisos:000000000000000000000001", aviso.clave)
        assertEquals("DMH-2026-001", aviso.identificadorOficial)
        assertEquals(ultimaVezNotificado, aviso.ultimaVezNotificado)
        assertEquals(listOf("Amambay", "Concepción"), aviso.departamentos)
        assertEquals(fechaEmision, aviso.fechaEmision)
        assertEquals(fechaEmision, aviso.vigenciaInicio)
        assertEquals(primeraVezVisto, aviso.primeraVezVisto)
        assertEquals(ahora, aviso.ultimaVezVisto)
        assertNull(aviso.vigenciaFin)
    }

    private fun entrante(
        texto: String = "Celdas de tormentas.",
        fechaEmision: Instant = Instant.parse("2026-12-15T13:34:07Z")
    ): AvisoDmh {
        return AvisoDmh(
            fenomeno = "Lluvias intensas.",
            fechaEmision = fechaEmision,
            zonaCobertura = "Norte.",
            departamentos = listOf("Amambay", "Concepción"),
            texto = texto
        )
    }
}
