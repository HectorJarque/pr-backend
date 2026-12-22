package com.ordexa.backend.inventory.domain.model

import java.util.UUID

/** RF-19 y RF-20: `ordexa:` seguido de un UUID v4 en minúsculas, sin nada más. */
object ContenidoQr {
    private val formato = Regex("ordexa:([0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12})")

    fun crear(id: UUID): String = "ordexa:$id"

    fun leer(texto: String): UUID? = formato.matchEntire(texto)?.let { UUID.fromString(it.groupValues[1]) }
}
