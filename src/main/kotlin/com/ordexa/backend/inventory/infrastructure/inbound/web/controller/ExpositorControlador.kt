package com.ordexa.backend.inventory.infrastructure.inbound.web.controller

import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import com.ordexa.backend.inventory.application.port.inbound.VerExpositor

@RestController
class ExpositorControlador(private val expositor: VerExpositor) {
    @GetMapping("/inventarios/{inventarioId}/expositor")
    fun ver(
        @PathVariable inventarioId: String,
        @RequestParam(required = false) pagina: Int?,
        @RequestParam(required = false) tamano: Int?,
        autenticacion: Authentication,
    ) = expositor.ver(autenticacion.name, inventarioId, pagina, tamano)
}
