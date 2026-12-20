package com.ordexa.backend.accounts.domain.model

import java.time.Instant

data class Usuario(
    val id: String,
    val correo: String,
    val hashContrasena: String,
    val estado: EstadoUsuario,
    val creadoEn: Instant,
) {
    override fun toString() = "Usuario(id=$id, correo=$correo, estado=$estado)"
}
