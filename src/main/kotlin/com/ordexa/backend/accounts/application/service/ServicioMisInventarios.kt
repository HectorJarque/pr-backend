package com.ordexa.backend.accounts.application.service

import com.ordexa.backend.accounts.application.dto.ResultadoInventarioConRol
import com.ordexa.backend.accounts.application.port.inbound.ListarMisInventarios
import com.ordexa.backend.accounts.application.port.outbound.RepositorioInventarios
import com.ordexa.backend.accounts.application.port.outbound.RepositorioMembresias

class ServicioMisInventarios(
    private val membresias: RepositorioMembresias,
    private val inventarios: RepositorioInventarios,
) : ListarMisInventarios {

    override fun listar(usuarioId: String): List<ResultadoInventarioConRol> =
        membresias.listarPorUsuario(usuarioId).sortedBy { it.creadaEn }.mapNotNull { m ->
            inventarios.buscarPorId(m.inventarioId)?.let { ResultadoInventarioConRol(it.id, it.nombre, m.rol) }
        }
}
