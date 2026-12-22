package com.ordexa.backend.inventory.infrastructure.inbound.web.controller

import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import com.ordexa.backend.inventory.application.command.ComandoMovimiento
import com.ordexa.backend.inventory.application.port.inbound.RegistrarMovimiento
import com.ordexa.backend.inventory.infrastructure.inbound.web.dto.PeticionMovimiento

@RestController
class MovimientosControlador(private val movimientos: RegistrarMovimiento) {
    @PostMapping("/inventarios/{inventarioId}/objetos/{id}/movimientos")
    fun mover(
        @PathVariable inventarioId: String,
        @PathVariable id: String,
        @RequestBody peticion: PeticionMovimiento,
        autenticacion: Authentication,
    ) = movimientos.mover(
        ComandoMovimiento(autenticacion.name, inventarioId, id, peticion.tipo, peticion.cantidad),
    )
}
