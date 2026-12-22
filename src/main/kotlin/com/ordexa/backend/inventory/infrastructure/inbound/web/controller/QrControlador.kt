package com.ordexa.backend.inventory.infrastructure.inbound.web.controller

import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import com.ordexa.backend.inventory.application.port.inbound.GenerarQrObjeto
import org.springframework.http.MediaType

@RestController
class QrControlador(private val qr: GenerarQrObjeto) {
    @GetMapping("/inventarios/{inventarioId}/objetos/{id}/qr", produces = [MediaType.IMAGE_PNG_VALUE])
    fun generar(@PathVariable inventarioId: String, @PathVariable id: String, autenticacion: Authentication): ByteArray =
        qr.generar(autenticacion.name, inventarioId, id)
}
