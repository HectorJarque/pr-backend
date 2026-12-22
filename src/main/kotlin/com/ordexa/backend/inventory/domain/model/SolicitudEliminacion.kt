package com.ordexa.backend.inventory.domain.model

import java.time.Instant

enum class EstadoSolicitud { PENDIENTE, APROBADA, RECHAZADA }

data class SolicitudEliminacion(
    val id: String,
    val objetoId: String,
    val objetoNombre: String,
    val inventarioId: String,
    val solicitadaPor: String,
    val motivo: String,
    val estado: EstadoSolicitud,
    val resueltaPor: String?,
    val motivoResolucion: String?,
    val solicitadaEn: Instant,
    val resueltaEn: Instant?,
)
