package com.ordexa.backend.accounts.infrastructure.inbound.web.controller

import com.ordexa.backend.accounts.application.command.ComandoLogin
import com.ordexa.backend.accounts.application.command.ComandoRegistro
import com.ordexa.backend.accounts.application.port.inbound.IniciarSesion
import com.ordexa.backend.accounts.application.port.inbound.RegistrarUsuario
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.PeticionLogin
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.PeticionRegistro
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaSesion
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaUsuario
import com.ordexa.backend.accounts.infrastructure.inbound.web.mapper.aRespuesta
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/auth")
class AuthControlador(
    private val registrar: RegistrarUsuario,
    private val iniciar: IniciarSesion,
) {

    @PostMapping("/registro")
    fun registro(@RequestBody peticion: PeticionRegistro): ResponseEntity<RespuestaUsuario> {
        val resultado = registrar.registrar(ComandoRegistro(peticion.email.orEmpty(), peticion.contrasena.orEmpty()))
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado.aRespuesta())
    }

    @PostMapping("/login")
    fun login(@RequestBody peticion: PeticionLogin): RespuestaSesion =
        iniciar.iniciar(ComandoLogin(peticion.email.orEmpty(), peticion.contrasena.orEmpty())).aRespuesta()
}
