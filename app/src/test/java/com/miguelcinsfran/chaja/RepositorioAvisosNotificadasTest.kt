package com.miguelcinsfran.chaja

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.miguelcinsfran.chaja.ingesta.AvisoDmh
import com.miguelcinsfran.chaja.registro.BaseDatos
import com.miguelcinsfran.chaja.registro.RepositorioAvisos
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Instant

class RepositorioAvisosNotificadasTest {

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
    fun marcaUnaClaveNuevaYSoloCambiaUltimaVezNotificado() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        val marca = Instant.parse("2026-12-15T14:05:00Z")
        repositorio.sincronizar(listOf(entrante()), ahora)
        val antes = repositorio.todos()
        val clave = antes.single().clave

        val cambiadas = repositorio.marcarNotificadas(listOf(clave), marca)

        assertEquals(1, cambiadas)
        assertEquals(
            antes.map { it.copy(ultimaVezNotificado = marca) },
            repositorio.todos()
        )
    }

    @Test
    fun marcaVariasClavesYSoloCambiaUltimaVezNotificadoDeLasElegidas() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        val marca = Instant.parse("2026-12-15T14:05:00Z")
        val resultado = repositorio.sincronizar(
            listOf(
                entrante(),
                entrante(
                    fenomeno = "Vientos fuertes.",
                    departamentos = listOf("Central")
                ),
                entrante(
                    fenomeno = "Tormentas eléctricas.",
                    departamentos = listOf("Cordillera")
                )
            ),
            ahora
        )
        val antes = repositorio.todos()
        val elegidas = setOf(resultado.clavesNuevas[0], resultado.clavesNuevas[1])

        val cambiadas = repositorio.marcarNotificadas(elegidas, marca)

        assertEquals(2, cambiadas)
        val esperados = antes.map { aviso ->
            if (aviso.clave in elegidas) aviso.copy(ultimaVezNotificado = marca) else aviso
        }
        assertEquals(esperados, repositorio.todos())
    }

    @Test
    fun claveDesconocidaNoCambiaNadaYDevuelveCero() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        val marca = Instant.parse("2026-12-15T14:05:00Z")
        repositorio.sincronizar(listOf(entrante()), ahora)
        val antes = repositorio.todos()

        val cambiadas = repositorio.marcarNotificadas(listOf("dmh-avisos:clave-desconocida"), marca)

        assertEquals(0, cambiadas)
        assertEquals(antes, repositorio.todos())
    }

    @Test
    fun conjuntoVacioDevuelveCeroSinTocarLaBase() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        val marca = Instant.parse("2026-12-15T14:05:00Z")
        repositorio.sincronizar(listOf(entrante()), ahora)
        val antes = repositorio.todos()

        val cambiadas = repositorio.marcarNotificadas(emptyList(), marca)

        assertEquals(0, cambiadas)
        assertEquals(antes, repositorio.todos())
    }

    @Test
    fun laSegundaMarcaConFechaPosteriorNoPisaLaPrimera() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        val primeraMarca = Instant.parse("2026-12-15T14:05:00Z")
        val marcaPosterior = Instant.parse("2026-12-15T15:00:00Z")
        repositorio.sincronizar(listOf(entrante()), ahora)
        val antes = repositorio.todos()
        val clave = antes.single().clave

        assertEquals(1, repositorio.marcarNotificadas(listOf(clave), primeraMarca))
        val cambiadas = repositorio.marcarNotificadas(listOf(clave), marcaPosterior)

        assertEquals(0, cambiadas)
        assertEquals(
            antes.map { it.copy(ultimaVezNotificado = primeraMarca) },
            repositorio.todos()
        )
    }

    private fun entrante(
        fenomeno: String = "Lluvias intensas.",
        departamentos: List<String> = listOf("Amambay", "Concepción")
    ): AvisoDmh {
        return AvisoDmh(
            fenomeno = fenomeno,
            fechaEmision = Instant.parse("2026-12-15T13:34:07Z"),
            zonaCobertura = "Norte.",
            departamentos = departamentos,
            texto = "Celdas de tormentas."
        )
    }
}
