package com.ordexa.backend.accounts.application.port.inbound

import com.ordexa.backend.accounts.application.command.AdminSemilla
import com.ordexa.backend.accounts.application.command.ComandoAnadirMiembro
import com.ordexa.backend.accounts.application.command.ComandoAprobacion
import com.ordexa.backend.accounts.application.command.ComandoCambiarRol
import com.ordexa.backend.accounts.application.command.ComandoLogin
import com.ordexa.backend.accounts.application.command.ComandoRegistro
import com.ordexa.backend.accounts.application.command.ComandoRetirarMiembro
import com.ordexa.backend.accounts.application.dto.ResultadoCuentaPendiente
import com.ordexa.backend.accounts.application.dto.ResultadoInventarioConRol
import com.ordexa.backend.accounts.application.dto.ResultadoMiembro
import com.ordexa.backend.accounts.application.dto.ResultadoSemilla
import com.ordexa.backend.accounts.application.dto.ResultadoSesion
import com.ordexa.backend.accounts.application.dto.ResultadoUsuario
import com.ordexa.backend.accounts.domain.model.Rol

interface RegistrarUsuario {
    fun registrar(comando: ComandoRegistro): ResultadoUsuario
}

interface IniciarSesion {
    fun iniciar(comando: ComandoLogin): ResultadoSesion
}

interface ListarCuentasPendientes {
    fun listar(solicitanteId: String): List<ResultadoCuentaPendiente>
}

interface AprobarCuenta {
    fun aprobar(comando: ComandoAprobacion): ResultadoMiembro
}

interface GestionarMiembros {
    fun listar(solicitanteId: String, inventarioId: String): List<ResultadoMiembro>
    fun anadir(comando: ComandoAnadirMiembro): ResultadoMiembro
    fun cambiarRol(comando: ComandoCambiarRol): ResultadoMiembro
    fun retirar(comando: ComandoRetirarMiembro)
}

interface ListarMisInventarios {
    fun listar(usuarioId: String): List<ResultadoInventarioConRol>
}

interface ConsultarMembresia {
    fun rolEn(usuarioId: String, inventarioId: String): Rol?
}

interface ConsultarUsuario {
    fun correoDe(usuarioId: String): String?
}

interface SembrarAdministradores {
    fun sembrar(admins: List<AdminSemilla>): ResultadoSemilla
}
