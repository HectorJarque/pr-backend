package com.ordexa.backend.inventory.infrastructure.outbound.accounts

import com.ordexa.backend.accounts.application.port.inbound.ConsultarMembresia
import com.ordexa.backend.accounts.application.port.inbound.ConsultarUsuario
import com.ordexa.backend.inventory.application.port.outbound.PermisosInventarioExternos
import com.ordexa.backend.inventory.domain.model.RolInventario
import org.springframework.stereotype.Component

@Component
class ConsultaPermisosCuentas(
    private val membresias: ConsultarMembresia,
    private val usuarios: ConsultarUsuario,
) : PermisosInventarioExternos {
    override fun rolDe(usuarioId: String, inventarioId: String): RolInventario? =
        membresias.rolEn(usuarioId, inventarioId)?.let { RolInventario.valueOf(it.name) }

    override fun correoDe(usuarioId: String): String? = usuarios.correoDe(usuarioId)
}
