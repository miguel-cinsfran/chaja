package com.miguelcinsfran.chaja.ingesta

object FuenteCap {

    const val URL_INDICE = "https://cap-sources.s3.amazonaws.com/py-dmh-es/rss.xml"

    fun obtener(
        descargar: (String) -> String = { url -> ClienteDmh.descargar(url, ClienteDmh.ACEPTA_CAP) }
    ): List<AvisoCap> {
        val entradas = IndiceRssCap.parsear(descargar(URL_INDICE))
        return entradas.map { entrada -> ParserCap.parsear(descargar(entrada.enlace)) }
    }
}
