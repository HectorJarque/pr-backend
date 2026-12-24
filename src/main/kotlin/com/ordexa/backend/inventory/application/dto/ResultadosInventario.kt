package com.ordexa.backend.inventory.application.dto

import java.math.BigDecimal
import java.time.Instant

data class ResultadoObjeto(
    val id: String,
    val inventarioId: String,
    val nombre: String,
    val descripcion: String,
    val categoria: String?,
    val cantidad: Int,
    val precio: BigDecimal?,
    val iva: BigDecimal?,
    val tieneFoto: Boolean,
    val creadoEn: Instant,
    val actualizadoEn: Instant,
)

data class ResultadoRegistro(
    val id: String,
    val tipo: String,
    val objetoId: String,
    val objetoNombre: String,
    val cantidad: Int?,
    val stockResultante: Int?,
    val motivo: String?,
    val usuarioEmail: String,
    val fecha: Instant,
)

data class ResultadoSolicitud(
    val id: String,
    val objetoId: String,
    val objetoNombre: String,
    val motivo: String,
    val estado: String,
    val solicitadaPor: String,
    val resueltaPor: String?,
    val motivoResolucion: String?,
    val solicitadaEn: Instant,
    val resueltaEn: Instant?,
    val solicitadaPorCorreo: String? = null,
)
