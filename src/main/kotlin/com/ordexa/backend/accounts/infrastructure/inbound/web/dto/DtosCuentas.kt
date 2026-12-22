package com.ordexa.backend.accounts.infrastructure.inbound.web.dto

data class PeticionRegistro(val email: String? = null, val contrasena: String? = null) {
    override fun toString() = "PeticionRegistro(email=$email, contrasena=***)"
}

data class PeticionLogin(val email: String? = null, val contrasena: String? = null) {
    override fun toString() = "PeticionLogin(email=$email, contrasena=***)"
}

data class PeticionAprobacion(val inventarioId: String? = null, val rol: String? = null)

data class PeticionAnadirMiembro(val email: String? = null, val rol: String? = null)

data class PeticionCambiarRol(val rol: String? = null)

data class RespuestaUsuario(val id: String, val email: String, val estado: String)

data class RespuestaSesion(val token: String, val expiraEn: String) {
    override fun toString() = "RespuestaSesion(token=***, expiraEn=$expiraEn)"
}

data class RespuestaCuentaPendiente(val id: String, val email: String, val creadoEn: String)

data class RespuestaMiembro(val usuarioId: String, val email: String, val inventarioId: String, val rol: String)

data class RespuestaInventario(val inventarioId: String, val nombre: String, val rol: String)
