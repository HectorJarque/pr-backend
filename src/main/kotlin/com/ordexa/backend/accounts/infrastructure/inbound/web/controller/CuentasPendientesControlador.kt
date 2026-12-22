package com.ordexa.backend.accounts.infrastructure.inbound.web.controller

import com.ordexa.backend.accounts.application.command.ComandoAprobacion
import com.ordexa.backend.accounts.application.port.inbound.AprobarCuenta
import com.ordexa.backend.accounts.application.port.inbound.ListarCuentasPendientes
import com.ordexa.backend.accounts.infrastructure.inbound.security.usuarioId
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.PeticionAprobacion
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaCuentaPendiente
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaMiembro
import com.ordexa.backend.accounts.infrastructure.inbound.web.mapper.aRespuesta
import com.ordexa.backend.accounts.infrastructure.inbound.web.mapper.parsearRol
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class CuentasPendientesControlador(
    private val listarPendientes: ListarCuentasPendientes,
    private val aprobarCuenta: AprobarCuenta,
) {

    @GetMapping("/usuarios/pendientes")
    fun listar(autenticacion: Authentication): List<RespuestaCuentaPendiente> =
        listarPendientes.listar(autenticacion.usuarioId()).map { it.aRespuesta() }

    @PostMapping("/usuarios/pendientes/{usuarioId}/aprobacion")
    fun aprobar(
        @PathVariable usuarioId: String,
        @RequestBody peticion: PeticionAprobacion,
        autenticacion: Authentication,
    ): RespuestaMiembro =
        aprobarCuenta.aprobar(
            ComandoAprobacion(
                solicitanteId = autenticacion.usuarioId(),
                usuarioId = usuarioId,
                inventarioId = peticion.inventarioId.orEmpty(),
                rol = parsearRol(peticion.rol),
            ),
        ).aRespuesta()
}
