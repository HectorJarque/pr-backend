package org.example.backend.prueba.qr

import java.util.UUID

/** Formato exacto del texto de un QR de objeto (RF-19, RF-20): `ordexa:` seguido de un UUID v4 en minúsculas. */
object ContenidoQr {
    private val formato = Regex("ordexa:([0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12})")

    fun crear(id: UUID): String = "ordexa:$id"

    fun leer(texto: String): UUID? = formato.matchEntire(texto)?.let { UUID.fromString(it.groupValues[1]) }
}
