package com.ordexa.backend.inventory.domain.model

import java.time.Instant

enum class TipoRegistro { ENTRADA, SALIDA, SOLICITUD_ELIMINACION, ELIMINACION, RECHAZO_ELIMINACION }

data class RegistroHistorial(
    val id: String,
    val inventarioId: String,
    val tipo: TipoRegistro,
    val objetoId: String,
    val objetoNombre: String,
    val cantidad: Int?,
    val stockResultante: Int?,
    val motivo: String?,
    val usuarioId: String,
    val usuarioEmail: String,
    val fecha: Instant,
)
