package com.ordexa.backend.accounts.application.command

import com.ordexa.backend.accounts.domain.model.Rol

data class ComandoRegistro(val correo: String, val contrasena: String) {
    override fun toString() = "ComandoRegistro(correo=$correo, contrasena=***)"
}

data class ComandoLogin(val correo: String, val contrasena: String) {
    override fun toString() = "ComandoLogin(correo=$correo, contrasena=***)"
}

data class ComandoAprobacion(
    val solicitanteId: String,
    val usuarioId: String,
    val inventarioId: String,
    val rol: Rol,
)

data class ComandoAnadirMiembro(
    val solicitanteId: String,
    val inventarioId: String,
    val correo: String,
    val rol: Rol,
)

data class ComandoCambiarRol(
    val solicitanteId: String,
    val inventarioId: String,
    val usuarioId: String,
    val rol: Rol,
)

data class ComandoRetirarMiembro(
    val solicitanteId: String,
    val inventarioId: String,
    val usuarioId: String,
)

data class AdminSemilla(val correo: String, val contrasena: String, val nombreInventario: String) {
    override fun toString() = "AdminSemilla(correo=$correo, contrasena=***, nombreInventario=$nombreInventario)"
}
