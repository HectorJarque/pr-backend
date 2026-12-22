package com.ordexa.backend.accounts.infrastructure.inbound.web.controller

import com.ordexa.backend.accounts.application.port.inbound.ListarMisInventarios
import com.ordexa.backend.accounts.infrastructure.inbound.security.usuarioId
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaInventario
import com.ordexa.backend.accounts.infrastructure.inbound.web.mapper.aRespuesta
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class MisInventariosControlador(private val misInventarios: ListarMisInventarios) {

    @GetMapping("/mis-inventarios")
    fun listar(autenticacion: Authentication): List<RespuestaInventario> =
        misInventarios.listar(autenticacion.usuarioId()).map { it.aRespuesta() }
}
