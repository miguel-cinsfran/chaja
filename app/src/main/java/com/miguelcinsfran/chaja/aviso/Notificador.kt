package com.miguelcinsfran.chaja.aviso

import com.miguelcinsfran.chaja.registro.Aviso
import java.time.Instant

interface Notificador {

    suspend fun publicar(avisos: List<Aviso>, ahora: Instant): Int
}
