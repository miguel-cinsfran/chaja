package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.aviso.CompositorNotificacion
import com.miguelcinsfran.chaja.aviso.PlantillasNotificacion
import com.miguelcinsfran.chaja.registro.Aviso
import com.miguelcinsfran.chaja.registro.EstadoAviso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CompositorNotificacionTest {

    @Test
    fun tituloUsaElFenomenoConElMarcadorDeLaPlantilla() {
        val contenido = CompositorNotificacion.construir(aviso(), plantillas())

        assertEquals("Aviso meteorológico: Lluvias intensas.", contenido.titulo)
    }

    @Test
    fun cuerpoUneLosDepartamentosEnOrdenConLaEtiquetaYElTexto() {
        val contenido = CompositorNotificacion.construir(aviso(), plantillas())

        assertEquals(
            "Central, Amambay, Concepción. Nuevo. Celdas de tormentas en el norte.",
            contenido.cuerpo
        )
    }

    @Test
    fun textoOficialSeConservaTalCual() {
        val texto = "  Celdas de tormentas.\nMovimiento al este.  "
        val aviso = aviso().copy(texto = texto)

        val contenido = CompositorNotificacion.construir(aviso, plantillas())

        assertTrue(contenido.cuerpo.endsWith(texto))
        assertEquals(
            "Central, Amambay, Concepción. Nuevo. $texto",
            contenido.cuerpo
        )
    }

    @Test
    fun cambiarLaPlantillaNoCambiaElTextoDelAviso() {
        val aviso = aviso()
        val otrasPlantillas = PlantillasNotificacion(
            titulo = "Alerta: %1\$s",
            cuerpo = "%3\$s (%1\$s) %2\$s",
            etiquetaNuevo = "Recién publicado."
        )

        val contenido = CompositorNotificacion.construir(aviso, otrasPlantillas)

        assertEquals("Alerta: Lluvias intensas.", contenido.titulo)
        assertEquals(
            "Celdas de tormentas en el norte. (Central, Amambay, Concepción) Recién publicado.",
            contenido.cuerpo
        )
        assertTrue(contenido.cuerpo.contains(aviso.texto))
    }

    private fun plantillas(): PlantillasNotificacion {
        return PlantillasNotificacion(
            titulo = "Aviso meteorológico: %1\$s",
            cuerpo = "%1\$s. %2\$s %3\$s",
            etiquetaNuevo = "Nuevo."
        )
    }

    private fun aviso(): Aviso {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")
        return Aviso(
            clave = "dmh-avisos:clave-1",
            fuente = "dmh-avisos",
            identificadorOficial = null,
            fenomeno = "Lluvias intensas.",
            zonaCobertura = "Norte.",
            departamentos = listOf("Central", "Amambay", "Concepción"),
            fechaEmision = Instant.parse("2026-12-15T13:34:07Z"),
            texto = "Celdas de tormentas en el norte.",
            estado = EstadoAviso.NUEVO,
            huella = "sha256:clave-1",
            primeraVezVisto = ahora,
            ultimaVezVisto = ahora,
            ultimaVezNotificado = null,
            vigenciaInicio = Instant.parse("2026-12-15T13:34:07Z"),
            vigenciaFin = null
        )
    }
}
