package com.ordexa.backend.inventory.infrastructure.outbound.persistence.mapper

import com.ordexa.backend.inventory.domain.model.Objeto
import com.ordexa.backend.inventory.domain.model.RegistroHistorial
import com.ordexa.backend.inventory.domain.model.SolicitudEliminacion
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.document.DocumentoHistorial
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.document.DocumentoObjeto
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.document.DocumentoSolicitud
import org.bson.types.Decimal128

fun Objeto.aDocumento() = DocumentoObjeto(
    id, inventarioId, nombre, nombreNormalizado, descripcion, categoria, categoriaNormalizada, cantidad,
    precio?.let(::Decimal128), iva?.let(::Decimal128), fotoId, creadoEn, actualizadoEn,
)

fun DocumentoObjeto.aDominio() = Objeto(
    id, inventarioId, nombre, nombreNormalizado, descripcion, categoria, categoriaNormalizada, cantidad,
    precio?.bigDecimalValue(), iva?.bigDecimalValue(), fotoId, creadoEn, actualizadoEn,
)

fun RegistroHistorial.aDocumento() = DocumentoHistorial(
    id, inventarioId, tipo, objetoId, objetoNombre, cantidad, stockResultante, motivo, usuarioId, usuarioEmail, fecha,
)

fun DocumentoHistorial.aDominio() = RegistroHistorial(
    id, inventarioId, tipo, objetoId, objetoNombre, cantidad, stockResultante, motivo, usuarioId, usuarioEmail, fecha,
)

fun SolicitudEliminacion.aDocumento() = DocumentoSolicitud(
    id, objetoId, objetoNombre, inventarioId, solicitadaPor, motivo, estado, resueltaPor, motivoResolucion,
    solicitadaEn, resueltaEn,
)

fun DocumentoSolicitud.aDominio() = SolicitudEliminacion(
    id, objetoId, objetoNombre, inventarioId, solicitadaPor, motivo, estado, resueltaPor, motivoResolucion,
    solicitadaEn, resueltaEn,
)
