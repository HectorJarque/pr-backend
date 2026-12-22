package com.ordexa.backend.inventory.domain

import com.ordexa.backend.inventory.domain.model.ContenidoQr
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ContenidoQrTest {
    private val id = UUID.fromString("3f2b8c1e-9a4d-4e6f-8b2a-1c5d7e9f0a3b")

    @Test
    fun `RF-20 el formato exacto devuelve el UUID`() {
        assertEquals(id, ContenidoQr.leer(ContenidoQr.crear(id)))
    }

    @Test
    fun `RF-20 cualquier otro texto se rechaza`() {
        listOf("", "https://example.com", "ordexa:123", "ORDEXA:$id", " ordexa:$id", "ordexa:$id\n")
            .forEach { assertNull(ContenidoQr.leer(it), it) }
    }
}
