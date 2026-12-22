package com.ordexa.backend.inventory.application.command

import java.math.BigDecimal

data class ComandoCrearObjeto(
    val usuarioId: String,
    val inventarioId: String,
    val idRecibido: String? = null,
    val nombre: String = "",
    val descripcion: String? = null,
    val categoria: String? = null,
    val cantidad: BigDecimal? = null,
    val precio: BigDecimal? = null,
    val iva: BigDecimal? = null,
)

/** Solo cambian los campos incluidos en `presentes`. El id y la cantidad no se pueden editar. */
data class ComandoEditarObjeto(
    val usuarioId: String,
    val inventarioId: String,
    val objetoId: String,
    val presentes: Set<String>,
    val nombre: String? = null,
    val descripcion: String? = null,
    val categoria: String? = null,
    val precio: BigDecimal? = null,
    val iva: BigDecimal? = null,
)

class ComandoSubirFoto(
    val usuarioId: String,
    val inventarioId: String,
    val objetoId: String,
    val bytes: ByteArray,
    val tipo: String?,
)

data class ComandoMovimiento(
    val usuarioId: String,
    val inventarioId: String,
    val objetoId: String,
    val tipo: String?,
    val cantidad: BigDecimal?,
)

data class ComandoSolicitarEliminacion(
    val usuarioId: String,
    val inventarioId: String,
    val objetoId: String,
    val motivo: String?,
)

data class ComandoResolverSolicitud(
    val usuarioId: String,
    val inventarioId: String,
    val solicitudId: String,
    val decision: String?,
    val motivoResolucion: String?,
)
