package com.ordexa.backend.accounts.application.service

import com.ordexa.backend.accounts.application.port.inbound.ConsultarUsuario
import com.ordexa.backend.accounts.application.port.outbound.RepositorioUsuarios

class ServicioConsultaUsuario(private val usuarios: RepositorioUsuarios) : ConsultarUsuario {
    override fun correoDe(usuarioId: String): String? = usuarios.buscarPorId(usuarioId)?.correo
}
