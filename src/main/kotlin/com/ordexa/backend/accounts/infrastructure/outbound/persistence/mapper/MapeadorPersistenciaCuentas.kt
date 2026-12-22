package com.ordexa.backend.accounts.infrastructure.outbound.persistence.mapper

import com.ordexa.backend.accounts.domain.model.CorreoAutorizado
import com.ordexa.backend.accounts.domain.model.Inventario
import com.ordexa.backend.accounts.domain.model.Membresia
import com.ordexa.backend.accounts.domain.model.Usuario
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.document.DocumentoCorreoAutorizado
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.document.DocumentoInventario
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.document.DocumentoMembresia
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.document.DocumentoUsuario

fun Usuario.aDocumento() = DocumentoUsuario(id, correo, hashContrasena, estado, creadoEn)

fun DocumentoUsuario.aDominio() = Usuario(id, email, passwordHash, estado, creadoEn)

fun CorreoAutorizado.aDocumento() = DocumentoCorreoAutorizado(email = correo, anadidoEn = anadidoEn)

fun Inventario.aDocumento() = DocumentoInventario(id, adminId, nombre)

fun DocumentoInventario.aDominio() = Inventario(id, adminId, nombre)

fun Membresia.aDocumento() = DocumentoMembresia(id, usuarioId, inventarioId, rol, creadaPor, creadaEn)

fun DocumentoMembresia.aDominio() = Membresia(id, usuarioId, inventarioId, rol, creadaPor, creadaEn)
