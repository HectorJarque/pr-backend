package com.ordexa.backend.accounts.application.dto

import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Rol
import java.time.Instant

data class ResultadoUsuario(val id: String, val correo: String, val estado: EstadoUsuario)

data class ResultadoSesion(val usuarioId: String, val token: String, val expiraEn: Instant) {
    override fun toString() = "ResultadoSesion(usuarioId=$usuarioId, token=***, expiraEn=$expiraEn)"
}

data class ResultadoCuentaPendiente(val id: String, val correo: String, val creadoEn: Instant)

data class ResultadoMiembro(val usuarioId: String, val correo: String, val inventarioId: String, val rol: Rol)

data class ResultadoInventarioConRol(val inventarioId: String, val nombre: String, val rol: Rol)

data class ResultadoSemilla(val creados: Int, val existentes: Int)
