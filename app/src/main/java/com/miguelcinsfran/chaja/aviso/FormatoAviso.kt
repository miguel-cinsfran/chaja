package com.miguelcinsfran.chaja.aviso

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object FormatoAviso {

    private val formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

    fun fecha(instante: Instant, zona: ZoneId = ZoneId.systemDefault()): String {
        return formato.withZone(zona).format(instante)
    }
}
