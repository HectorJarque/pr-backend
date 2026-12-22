package com.ordexa.backend.inventory.domain.model

import java.math.BigDecimal
import java.time.Instant

data class Objeto(
    val id: String,
    val inventarioId: String,
    val nombre: String,
    val nombreNormalizado: String,
    val descripcion: String,
    val categoria: String?,
    val categoriaNormalizada: String?,
    val cantidad: Int,
    val precio: BigDecimal?,
    val iva: BigDecimal?,
    val fotoId: String?,
    val creadoEn: Instant,
    val actualizadoEn: Instant,
)
