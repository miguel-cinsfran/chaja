package com.miguelcinsfran.chaja.ajustes

import java.time.Instant

data class Ajustes(
    val departamentos: List<String> = emptyList(),
    val intervaloMinutos: Int = 15,
    val ultimaRevision: Instant? = null,
    val ultimoError: String? = null
)
