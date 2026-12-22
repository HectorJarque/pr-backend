package com.ordexa.backend.inventory.infrastructure.inbound.web.controller

import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import com.ordexa.backend.inventory.application.command.ComandoResolverSolicitud
import com.ordexa.backend.inventory.application.command.ComandoSolicitarEliminacion
import com.ordexa.backend.inventory.application.port.inbound.GestionarSolicitudes
import com.ordexa.backend.inventory.infrastructure.inbound.web.dto.PeticionResolucion
import com.ordexa.backend.inventory.infrastructure.inbound.web.dto.PeticionSolicitud
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

@RestController
@RequestMapping("/inventarios/{inventarioId}")
class SolicitudesControlador(private val solicitudes: GestionarSolicitudes) {
    @PostMapping("/objetos/{id}/solicitudes-eliminacion")
    fun solicitar(
        @PathVariable inventarioId: String,
        @PathVariable id: String,
        @RequestBody peticion: PeticionSolicitud,
        autenticacion: Authentication,
    ) = ResponseEntity.status(HttpStatus.CREATED).body(
        solicitudes.solicitar(ComandoSolicitarEliminacion(autenticacion.name, inventarioId, id, peticion.motivo)),
    )

    @GetMapping("/solicitudes-eliminacion")
    fun listar(
        @PathVariable inventarioId: String,
        @RequestParam(required = false) estado: String?,
        autenticacion: Authentication,
    ) = solicitudes.listar(autenticacion.name, inventarioId, estado)

    @PostMapping("/solicitudes-eliminacion/{solicitudId}/resolucion")
    fun resolver(
        @PathVariable inventarioId: String,
        @PathVariable solicitudId: String,
        @RequestBody peticion: PeticionResolucion,
        autenticacion: Authentication,
    ) = solicitudes.resolver(
        ComandoResolverSolicitud(
            autenticacion.name, inventarioId, solicitudId, peticion.decision, peticion.motivoResolucion,
        ),
    )
}
