package com.ordexa.backend.shared.infrastructure.config

import org.springframework.boot.context.properties.ConfigurationProperties

/** Configuración propia, con prefijo `ordexa`. En el servidor llega por variables de entorno (ver `.env.example`). */
@ConfigurationProperties("ordexa")
data class PropiedadesOrdexa(
    val token: Token = Token(),
    val semilla: Semilla = Semilla(),
) {
    data class Token(
        val secreto: String = "",
        val emisor: String = "ordexa",
        val duracionMinutos: Long = 60,
    ) {
        override fun toString() = "Token(emisor=$emisor, duracionMinutos=$duracionMinutos)"
    }

    data class Semilla(val administradores: List<Administrador> = emptyList())

    data class Administrador(
        val correo: String = "",
        val contrasena: String = "",
        val nombreInventario: String = "Inventario principal",
    ) {
        override fun toString() = "Administrador(correo=$correo, nombreInventario=$nombreInventario)"
    }
}
