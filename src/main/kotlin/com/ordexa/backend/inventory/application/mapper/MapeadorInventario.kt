package com.ordexa.backend.inventory.application.mapper

import com.ordexa.backend.inventory.application.dto.ResultadoObjeto
import com.ordexa.backend.inventory.application.dto.ResultadoRegistro
import com.ordexa.backend.inventory.application.dto.ResultadoSolicitud
import com.ordexa.backend.inventory.domain.model.Objeto
import com.ordexa.backend.inventory.domain.model.RegistroHistorial
import com.ordexa.backend.inventory.domain.model.SolicitudEliminacion

fun Objeto.aResultado() = ResultadoObjeto(
    id, inventarioId, nombre, descripcion, categoria, cantidad, precio, iva, fotoId != null, creadoEn, actualizadoEn,
)

fun RegistroHistorial.aResultado() = ResultadoRegistro(
    id, tipo.name, objetoId, objetoNombre, cantidad, stockResultante, motivo, usuarioEmail, fecha,
)

fun SolicitudEliminacion.aResultado() = ResultadoSolicitud(
    id, objetoId, objetoNombre, motivo, estado.name, solicitadaPor, resueltaPor, motivoResolucion, solicitadaEn,
    resueltaEn,
)
