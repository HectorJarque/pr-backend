package com.ordexa.backend.inventory.infrastructure.outbound.persistence.document

import com.ordexa.backend.inventory.domain.model.EstadoSolicitud
import com.ordexa.backend.inventory.domain.model.TipoRegistro
import org.bson.types.Decimal128
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import java.time.Instant

@Document("objetos")
data class DocumentoObjeto(
    @Id val id: String,
    val inventarioId: String,
    val nombre: String,
    val nombreNormalizado: String,
    val descripcion: String,
    val categoria: String?,
    val categoriaNormalizada: String?,
    val cantidad: Int,
    val precio: Decimal128?,
    val iva: Decimal128?,
    val fotoId: String?,
    val creadoEn: Instant,
    val actualizadoEn: Instant,
)

@Document("historial")
data class DocumentoHistorial(
    @Id val id: String,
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

@Document("solicitudesEliminacion")
data class DocumentoSolicitud(
    @Id val id: String,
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
