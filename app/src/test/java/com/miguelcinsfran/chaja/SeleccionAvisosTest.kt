package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.aviso.SeleccionAvisos
import com.miguelcinsfran.chaja.registro.Aviso
import com.miguelcinsfran.chaja.registro.EstadoAviso
import com.miguelcinsfran.chaja.registro.ResultadoConciliacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SeleccionAvisosTest {

    @Test
    fun soloDevuelveLosNuevosSinNotificarConElDepartamentoElegidoYConservaElOrden() {
        val nuevoCentral = aviso("clave-central", EstadoAviso.NUEVO, listOf("Central"))
        val actualizadoCentral = aviso("clave-actualizado", EstadoAviso.ACTUALIZADO, listOf("Central"))
        val nuevoSinClaveNueva = aviso("clave-no-nueva", EstadoAviso.NUEVO, listOf("Central"))
        val finalizadoAmambay = aviso("clave-finalizado", EstadoAviso.FINALIZADO, listOf("Amambay"))
        val nuevoAmambay = aviso("clave-amambay", EstadoAviso.NUEVO, listOf("Amambay", "Concepción"))
        val nuevoCordillera = aviso("clave-cordillera", EstadoAviso.NUEVO, listOf("Cordillera"))
        val resultado = ResultadoConciliacion(
            avisos = listOf(
                nuevoCentral,
                actualizadoCentral,
                nuevoSinClaveNueva,
                finalizadoAmambay,
                nuevoAmambay,
                nuevoCordillera
            ),
            clavesNuevas = listOf(
                nuevoCentral.clave,
                actualizadoCentral.clave,
                finalizadoAmambay.clave,
                nuevoAmambay.clave,
                nuevoCordillera.clave
            )
        )
        val avisosAntes = resultado.avisos.toList()

        val seleccion = SeleccionAvisos.nuevosParaDepartamentos(resultado, setOf("Central", "Amambay"))

        assertEquals(listOf(nuevoCentral, nuevoSinClaveNueva, nuevoAmambay), seleccion)
        assertEquals(avisosAntes, resultado.avisos)
    }

    @Test
    fun nuevoSinNotificarFueraDeClavesNuevasSeSelecciona() {
        val nuevo = aviso("clave-no-nueva", EstadoAviso.NUEVO, listOf("Central"))
        val resultado = ResultadoConciliacion(
            avisos = listOf(nuevo),
            clavesNuevas = emptyList()
        )

        val seleccion = SeleccionAvisos.nuevosParaDepartamentos(resultado, setOf("Central"))

        assertEquals(listOf(nuevo), seleccion)
    }

    @Test
    fun nuevoYaNotificadoEnClavesNuevasNoSeSelecciona() {
        val notificado =
            aviso(
                "clave-notificada",
                EstadoAviso.NUEVO,
                listOf("Central"),
                ultimaVezNotificado = Instant.parse("2026-12-15T15:00:00Z")
            )
        val resultado = ResultadoConciliacion(
            avisos = listOf(notificado),
            clavesNuevas = listOf(notificado.clave)
        )

        val seleccion = SeleccionAvisos.nuevosParaDepartamentos(resultado, setOf("Central"))

        assertTrue(seleccion.isEmpty())
    }

    @Test
    fun seleccionDeUnSoloDepartamento() {
        val deCentral = aviso("clave-central", EstadoAviso.NUEVO, listOf("Central"))
        val deAmambay = aviso("clave-amambay", EstadoAviso.NUEVO, listOf("Amambay"))
        val resultado = ResultadoConciliacion(
            avisos = listOf(deAmambay, deCentral),
            clavesNuevas = listOf(deAmambay.clave, deCentral.clave)
        )

        val seleccion = SeleccionAvisos.nuevosParaDepartamentos(resultado, setOf("Central"))

        assertEquals(listOf(deCentral), seleccion)
    }

    @Test
    fun seleccionDeVariosDepartamentos() {
        val deCentral = aviso("clave-central", EstadoAviso.NUEVO, listOf("Central"))
        val deCordillera = aviso("clave-cordillera", EstadoAviso.NUEVO, listOf("Cordillera"))
        val deAmambay = aviso("clave-amambay", EstadoAviso.NUEVO, listOf("Amambay"))
        val resultado = ResultadoConciliacion(
            avisos = listOf(deCentral, deCordillera, deAmambay),
            clavesNuevas = listOf(deCentral.clave, deCordillera.clave, deAmambay.clave)
        )

        val seleccion = SeleccionAvisos.nuevosParaDepartamentos(resultado, setOf("Amambay", "Cordillera"))

        assertEquals(listOf(deCordillera, deAmambay), seleccion)
    }

    @Test
    fun conjuntoVacioDevuelveVacio() {
        val deCentral = aviso("clave-central", EstadoAviso.NUEVO, listOf("Central"))
        val resultado = ResultadoConciliacion(
            avisos = listOf(deCentral),
            clavesNuevas = listOf(deCentral.clave)
        )

        val seleccion = SeleccionAvisos.nuevosParaDepartamentos(resultado, emptySet())

        assertTrue(seleccion.isEmpty())
    }

    @Test
    fun departamentoDesconocidoDevuelveVacio() {
        val deCentral = aviso("clave-central", EstadoAviso.NUEVO, listOf("Central"))
        val resultado = ResultadoConciliacion(
            avisos = listOf(deCentral),
            clavesNuevas = listOf(deCentral.clave)
        )

        val seleccion = SeleccionAvisos.nuevosParaDepartamentos(resultado, setOf("Departamento que no existe"))

        assertTrue(seleccion.isEmpty())
    }

    private fun aviso(
        clave: String,
        estado: EstadoAviso,
        departamentos: List<String>,
        ultimaVezNotificado: Instant? = null
    ): Aviso {
        val fechaEmision = Instant.parse("2026-12-15T13:34:07Z")
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        return Aviso(
            clave = clave,
            fuente = "dmh-avisos",
            identificadorOficial = null,
            fenomeno = "Lluvias intensas.",
            zonaCobertura = "Norte.",
            departamentos = departamentos,
            fechaEmision = fechaEmision,
            texto = "Celdas de tormentas.",
            estado = estado,
            huella = "sha256:$clave",
            primeraVezVisto = ahora,
            ultimaVezVisto = ahora,
            ultimaVezNotificado = ultimaVezNotificado,
            vigenciaInicio = fechaEmision,
            vigenciaFin = if (estado == EstadoAviso.FINALIZADO) ahora else null
        )
    }
}
