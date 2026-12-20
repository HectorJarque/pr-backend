package com.ordexa.backend.accounts.application.service

import com.ordexa.backend.accounts.application.command.ComandoRegistro
import com.ordexa.backend.accounts.application.dto.ResultadoUsuario
import com.ordexa.backend.accounts.application.mapper.aResultado
import com.ordexa.backend.accounts.application.port.inbound.RegistrarUsuario
import com.ordexa.backend.accounts.application.port.outbound.CifradorContrasenas
import com.ordexa.backend.accounts.application.port.outbound.RepositorioUsuarios
import com.ordexa.backend.accounts.domain.exception.CodigosCuentas
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Usuario
import com.ordexa.backend.accounts.domain.service.ReglasCredenciales
import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import java.time.Clock
import java.util.UUID

class ServicioRegistro(
    private val usuarios: RepositorioUsuarios,
    private val cifrador: CifradorContrasenas,
    private val reloj: Clock,
) : RegistrarUsuario {

    override fun registrar(comando: ComandoRegistro): ResultadoUsuario {
        val correo = ReglasCredenciales.normalizarCorreo(comando.correo)
        val campos = buildList {
            if (! ReglasCredenciales.correoValido(correo)) add("correo")
            if (! ReglasCredenciales.contrasenaValida(comando.contrasena)) add("contrasena")
        }
        if (campos.isNotEmpty()) {
            throw ErrorValidacion(CodigosCuentas.DATOS_NO_VALIDOS, "Hay campos con datos no válidos", campos)
        }
        val usuario = Usuario(
            id = UUID.randomUUID().toString(),
            correo = correo,
            hashContrasena = cifrador.cifrar(comando.contrasena),
            estado = EstadoUsuario.PENDIENTE,
            creadoEn = reloj.instant(),
        )
        if (! usuarios.crear(usuario)) {
            throw Conflicto(CodigosCuentas.CORREO_YA_REGISTRADO, "El correo ya está registrado")
        }
        return usuario.aResultado()
    }
}
