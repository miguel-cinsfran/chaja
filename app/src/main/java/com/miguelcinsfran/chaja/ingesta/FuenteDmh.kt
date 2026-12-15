package com.miguelcinsfran.chaja.ingesta

object FuenteDmh {

    fun obtener(url: String = ClienteDmh.URL_AVISOS): AvisoDmh? {
        return ParserDmh.parsearOpcional(ClienteDmh.descargar(url))
    }
}
