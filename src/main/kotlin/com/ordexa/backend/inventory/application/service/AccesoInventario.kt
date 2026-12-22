package com.ordexa.backend.inventory.application.service

import com.ordexa.backend.inventory.application.port.outbound.PermisosInventarioExternos
import com.ordexa.backend.inventory.application.port.outbound.RepositorioObjetos
import com.ordexa.backend.inventory.domain.exception.CodigosInventario
import com.ordexa.backend.inventory.domain.model.Objeto
import com.ordexa.backend.inventory.domain.model.RolInventario
import com.ordexa.backend.inventory.domain.service.ReglasObjeto
import com.ordexa.backend.shared.domain.exception.NoEncontrado
import com.ordexa.backend.shared.domain.exception.SinPermiso

/** Sin membresía es 404 y con un rol insuficiente es 403 (RF-14). */
class AccesoInventario(
    private val permisos: PermisosInventarioExternos,
    private val objetos: RepositorioObjetos,
) {
    fun exigirMiembro(usuarioId: String, inventarioId: String): RolInventario =
        permisos.rolDe(usuarioId, inventarioId)
            ?: throw NoEncontrado(CodigosInventario.INVENTARIO_NO_ENCONTRADO, "El inventario no existe")

    fun exigirEdicion(usuarioId: String, inventarioId: String) {
        if (exigirMiembro(usuarioId, inventarioId) == RolInventario.LECTOR) sinPermiso()
    }

    fun exigirAdmin(usuarioId: String, inventarioId: String) {
        if (exigirMiembro(usuarioId, inventarioId) != RolInventario.ADMIN) sinPermiso()
    }

    fun objeto(inventarioId: String, objetoId: String): Objeto {
        ReglasObjeto.exigirUuid(objetoId)
        return objetos.buscarPorId(objetoId.lowercase())?.takeIf { it.inventarioId == inventarioId }
            ?: noEncontrado()
    }

    fun correo(usuarioId: String): String = permisos.correoDe(usuarioId) ?: usuarioId

    fun noEncontrado(): Nothing =
        throw NoEncontrado(CodigosInventario.OBJETO_NO_ENCONTRADO, "El objeto no existe")

    private fun sinPermiso(): Nothing =
        throw SinPermiso(CodigosInventario.PERMISO_INSUFICIENTE, "No tienes permiso para esta acción")
}
