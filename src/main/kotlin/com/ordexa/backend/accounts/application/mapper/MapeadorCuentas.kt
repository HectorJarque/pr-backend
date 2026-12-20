package com.ordexa.backend.accounts.application.mapper

import com.ordexa.backend.accounts.application.dto.ResultadoCuentaPendiente
import com.ordexa.backend.accounts.application.dto.ResultadoMiembro
import com.ordexa.backend.accounts.application.dto.ResultadoUsuario
import com.ordexa.backend.accounts.domain.model.Membresia
import com.ordexa.backend.accounts.domain.model.Usuario

fun Usuario.aResultado() = ResultadoUsuario(id, correo, estado)

fun Usuario.aCuentaPendiente() = ResultadoCuentaPendiente(id, correo, creadoEn)

fun miembro(usuario: Usuario, membresia: Membresia) =
    ResultadoMiembro(usuario.id, usuario.correo, membresia.inventarioId, membresia.rol)
