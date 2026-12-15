package com.miguelcinsfran.chaja

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.miguelcinsfran.chaja.ingesta.AvisoDmh
import com.miguelcinsfran.chaja.registro.BaseDatos
import com.miguelcinsfran.chaja.registro.RepositorioAvisos
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

class RepositorioAvisosFlujoTest {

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
    fun alAbrirLaBaseElFlowEmiteUnaListaVacia() = runBlocking {
        val avisos = withTimeout(5_000) { repositorio.avisos.first() }

        assertTrue(avisos.isEmpty())
    }

    @Test
    fun despuesDeSincronizarElFlowEmiteElAvisoGuardado() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        val resultado = repositorio.sincronizar(listOf(entrante()), ahora)

        val avisos = withTimeout(5_000) { repositorio.avisos.first() }

        assertEquals(resultado.avisos, avisos)
        assertEquals(repositorio.todos(), avisos)
    }

    @Test
    fun elFlowConservaLaCantidadYElOrdenDeLaConsulta() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        val fechaAntigua = Instant.parse("2026-12-15T10:00:00Z")
        val fechaReciente = Instant.parse("2026-12-15T13:34:07Z")
        repositorio.sincronizar(
            listOf(
                entrante(
                    fenomeno = "Lluvias intensas.",
                    departamentos = listOf("Amambay"),
                    fechaEmision = fechaAntigua
                ),
                entrante(
                    fenomeno = "Vientos fuertes.",
                    departamentos = listOf("Central"),
                    fechaEmision = fechaReciente
                ),
                entrante(
                    fenomeno = "Tormentas eléctricas.",
                    departamentos = listOf("Cordillera"),
                    fechaEmision = fechaReciente
                )
            ),
            ahora
        )

        val avisos = withTimeout(5_000) { repositorio.avisos.first() }

        assertEquals(3, avisos.size)
        val esperado = avisos.sortedWith(
            compareByDescending<com.miguelcinsfran.chaja.registro.Aviso> { it.fechaEmision }
                .thenBy { it.clave }
        )
        assertEquals(esperado, avisos)
        assertEquals(repositorio.todos(), avisos)
    }

    @Test
    fun elFlowReflejaMarcarNotificadasSinCambiarElRestoDelAviso() = runBlocking {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        val marca = Instant.parse("2026-12-15T14:05:00Z")
        repositorio.sincronizar(listOf(entrante()), ahora)
        val antes = repositorio.todos()
        val clave = antes.single().clave

        repositorio.marcarNotificadas(listOf(clave), marca)

        val avisos = withTimeout(5_000) { repositorio.avisos.first() }
        assertEquals(
            antes.map { it.copy(ultimaVezNotificado = marca) },
            avisos
        )
    }

    private fun entrante(
        fenomeno: String = "Lluvias intensas.",
        departamentos: List<String> = listOf("Amambay", "Concepción"),
        fechaEmision: Instant = Instant.parse("2026-12-15T13:34:07Z")
    ): AvisoDmh {
        return AvisoDmh(
            fenomeno = fenomeno,
            fechaEmision = fechaEmision,
            zonaCobertura = "Norte.",
            departamentos = departamentos,
            texto = "Celdas de tormentas."
        )
    }
}
