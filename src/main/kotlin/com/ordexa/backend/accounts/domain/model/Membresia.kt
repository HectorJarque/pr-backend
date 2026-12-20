package com.ordexa.backend.accounts.domain.model

import java.time.Instant

data class Membresia(
    val id: String,
    val usuarioId: String,
    val inventarioId: String,
    val rol: Rol,
    val creadaPor: String,
    val creadaEn: Instant,
)
