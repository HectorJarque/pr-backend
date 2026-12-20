package com.ordexa.backend.accounts.application.service

import com.ordexa.backend.accounts.application.port.outbound.RepositorioMembresias
import com.ordexa.backend.accounts.domain.exception.CodigosCuentas
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.shared.domain.exception.NoEncontrado
import com.ordexa.backend.shared.domain.exception.SinPermiso

/** Comprobaciones de rol por inventario: sin membresía es 404 y con un rol insuficiente es 403 (RF-14). */
internal class PermisosInventario(private val membresias: RepositorioMembresias) {

    fun exigirAdmin(usuarioId: String, inventarioId: String) {
        val membresia = membresias.buscar(usuarioId, inventarioId)
            ?: throw NoEncontrado(CodigosCuentas.INVENTARIO_NO_ENCONTRADO, "El inventario no existe")
        if (membresia.rol != Rol.ADMIN) {
            throw SinPermiso(CodigosCuentas.PERMISO_INSUFICIENTE, "No tienes permiso para esta acción")
        }
    }
}
