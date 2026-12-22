package com.ordexa.backend.accounts.infrastructure.inbound.web.mapper

import com.ordexa.backend.accounts.application.dto.ResultadoCuentaPendiente
import com.ordexa.backend.accounts.application.dto.ResultadoInventarioConRol
import com.ordexa.backend.accounts.application.dto.ResultadoMiembro
import com.ordexa.backend.accounts.application.dto.ResultadoSesion
import com.ordexa.backend.accounts.application.dto.ResultadoUsuario
import com.ordexa.backend.accounts.domain.exception.CodigosCuentas
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaCuentaPendiente
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaInventario
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaMiembro
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaSesion
import com.ordexa.backend.accounts.infrastructure.inbound.web.dto.RespuestaUsuario
import com.ordexa.backend.shared.domain.exception.ErrorValidacion

fun ResultadoUsuario.aRespuesta() = RespuestaUsuario(id, correo, estado.name)

fun ResultadoSesion.aRespuesta() = RespuestaSesion(token, expiraEn.toString())

fun ResultadoCuentaPendiente.aRespuesta() = RespuestaCuentaPendiente(id, correo, creadoEn.toString())

fun ResultadoMiembro.aRespuesta() = RespuestaMiembro(usuarioId, correo, inventarioId, rol.name)

fun ResultadoInventarioConRol.aRespuesta() = RespuestaInventario(inventarioId, nombre, rol.name)

fun parsearRol(texto: String?): Rol =
    Rol.entries.firstOrNull { it.name.equals(texto?.trim(), ignoreCase = true) }
        ?: throw ErrorValidacion(CodigosCuentas.ROL_NO_VALIDO, "El rol no existe", listOf("rol"))
