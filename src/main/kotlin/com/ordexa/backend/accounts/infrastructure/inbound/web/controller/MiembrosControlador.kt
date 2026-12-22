package com.ordexa.backend.accounts.infrastructure.inbound.web.controller

import com.ordexa.backend.accounts.application.command.ComandoAnadirMiembro
import com.ordexa.backend.accounts.application.command.ComandoCambiarRol
import com.ordexa.backend.accounts.application.command.ComandoRetirarMiembro
import com.ordexa.backend.accounts.application.port.inbound.GestionarMiembros
import com.ordexa.backend.accounts.infrastructure.inbound.security.usuarioId
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.PeticionAnadirMiembro
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.PeticionCambiarRol
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaMiembro
import com.ordexa.backend.accounts.infrastructure.inbound.web.mapper.aRespuesta
import com.ordexa.backend.accounts.infrastructure.inbound.web.mapper.parsearRol
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/inventarios/{inventarioId}/miembros")
class MiembrosControlador(private val miembros: GestionarMiembros) {

    @GetMapping
    fun listar(@PathVariable inventarioId: String, autenticacion: Authentication): List<RespuestaMiembro> =
        miembros.listar(autenticacion.usuarioId(), inventarioId).map { it.aRespuesta() }

    @PostMapping
    fun anadir(
        @PathVariable inventarioId: String,
        @RequestBody peticion: PeticionAnadirMiembro,
        autenticacion: Authentication,
    ): ResponseEntity<RespuestaMiembro> {
        val comando = ComandoAnadirMiembro(autenticacion.usuarioId(), inventarioId, peticion.email.orEmpty(), parsearRol(peticion.rol))
        return ResponseEntity.status(HttpStatus.CREATED).body(miembros.anadir(comando).aRespuesta())
    }

    @PatchMapping("/{usuarioId}")
    fun cambiarRol(
        @PathVariable inventarioId: String,
        @PathVariable usuarioId: String,
        @RequestBody peticion: PeticionCambiarRol,
        autenticacion: Authentication,
    ): RespuestaMiembro =
        miembros.cambiarRol(ComandoCambiarRol(autenticacion.usuarioId(), inventarioId, usuarioId, parsearRol(peticion.rol))).aRespuesta()

    @DeleteMapping("/{usuarioId}")
    fun retirar(
        @PathVariable inventarioId: String,
        @PathVariable usuarioId: String,
        autenticacion: Authentication,
    ): ResponseEntity<Void> {
        miembros.retirar(ComandoRetirarMiembro(autenticacion.usuarioId(), inventarioId, usuarioId))
        return ResponseEntity.noContent().build()
    }
}
