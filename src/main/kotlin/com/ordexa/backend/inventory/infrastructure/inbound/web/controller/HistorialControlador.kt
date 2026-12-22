package com.ordexa.backend.inventory.infrastructure.inbound.web.controller

import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import com.ordexa.backend.inventory.application.port.inbound.ConsultarHistorial

@RestController
class HistorialControlador(private val historial: ConsultarHistorial) {
    @GetMapping("/inventarios/{inventarioId}/historial")
    fun listar(
        @PathVariable inventarioId: String,
        @RequestParam(required = false) objetoId: String?,
        @RequestParam(required = false) pagina: Int?,
        @RequestParam(required = false) tamano: Int?,
        autenticacion: Authentication,
    ) = historial.listar(autenticacion.name, inventarioId, objetoId, pagina, tamano)
}
