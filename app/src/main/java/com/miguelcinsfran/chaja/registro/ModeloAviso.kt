package com.miguelcinsfran.chaja.registro

import java.time.Instant

enum class EstadoAviso {
    NUEVO,
    ACTUALIZADO,
    FINALIZADO
}

data class Aviso(
    val clave: String,
    val fuente: String,
    val identificadorOficial: String?,
    val fenomeno: String,
    val zonaCobertura: String,
    val departamentos: List<String>,
    val fechaEmision: Instant,
    val texto: String,
    val estado: EstadoAviso,
    val huella: String,
    val primeraVezVisto: Instant,
    val ultimaVezVisto: Instant,
    val ultimaVezNotificado: Instant?,
    val vigenciaInicio: Instant,
    val vigenciaFin: Instant?
)
