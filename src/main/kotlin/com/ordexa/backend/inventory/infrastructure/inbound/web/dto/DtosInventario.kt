package com.ordexa.backend.inventory.infrastructure.inbound.web.dto

import java.math.BigDecimal

data class PeticionCrearObjeto(
    val id: String? = null,
    val nombre: String? = null,
    val descripcion: String? = null,
    val categoria: String? = null,
    val cantidad: BigDecimal? = null,
    val precio: BigDecimal? = null,
    val iva: BigDecimal? = null,
)

data class PeticionMovimiento(val tipo: String? = null, val cantidad: BigDecimal? = null)

data class PeticionSolicitud(val motivo: String? = null)

data class PeticionResolucion(val decision: String? = null, val motivoResolucion: String? = null)
