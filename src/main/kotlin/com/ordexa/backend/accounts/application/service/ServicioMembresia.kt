package com.ordexa.backend.accounts.application.service

import com.ordexa.backend.accounts.application.port.inbound.ConsultarMembresia
import com.ordexa.backend.accounts.application.port.outbound.RepositorioMembresias
import com.ordexa.backend.accounts.domain.model.Rol

/** Lo usa el contexto de inventario para saber qué rol tiene un usuario en un inventario. */
class ServicioMembresia(private val membresias: RepositorioMembresias) : ConsultarMembresia {

    override fun rolEn(usuarioId: String, inventarioId: String): Rol? =
        membresias.buscar(usuarioId, inventarioId)?.rol
}
