package com.ordexa.backend.accounts.domain.service

/** Reglas de formato de correo y contraseña (RF-01). El límite de 72 bytes es el de BCrypt. */
object ReglasCredenciales {
    const val CONTRASENA_MINIMA = 8
    const val CONTRASENA_MAXIMA_BYTES = 72
    private const val CORREO_MAXIMO = 254
    private val formatoCorreo = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")

    fun normalizarCorreo(correo: String): String = correo.trim().lowercase()

    fun correoValido(correo: String): Boolean = correo.length <= CORREO_MAXIMO && formatoCorreo.matches(correo)

    fun longitudAdmitida(contrasena: String): Boolean =
        contrasena.toByteArray(Charsets.UTF_8).size <= CONTRASENA_MAXIMA_BYTES

    fun contrasenaValida(contrasena: String): Boolean =
        contrasena.length >= CONTRASENA_MINIMA && longitudAdmitida(contrasena)
}
