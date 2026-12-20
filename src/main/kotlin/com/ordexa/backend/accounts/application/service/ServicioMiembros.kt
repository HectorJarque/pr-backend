package com.ordexa.backend.accounts.application.service

import com.ordexa.backend.accounts.application.command.ComandoAnadirMiembro
import com.ordexa.backend.accounts.application.command.ComandoCambiarRol
import com.ordexa.backend.accounts.application.command.ComandoRetirarMiembro
import com.ordexa.backend.accounts.application.dto.ResultadoMiembro
import com.ordexa.backend.accounts.application.mapper.miembro
import com.ordexa.backend.accounts.application.port.inbound.GestionarMiembros
import com.ordexa.backend.accounts.application.port.outbound.RepositorioMembresias
import com.ordexa.backend.accounts.application.port.outbound.RepositorioUsuarios
import com.ordexa.backend.accounts.domain.exception.CodigosCuentas
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Membresia
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.accounts.domain.service.ReglasCredenciales
import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.NoEncontrado
import java.time.Clock
import java.util.UUID

class ServicioMiembros(
    private val usuarios: RepositorioUsuarios,
    private val membresias: RepositorioMembresias,
    private val reloj: Clock,
) : GestionarMiembros {

    private val permisos = PermisosInventario(membresias)

    override fun listar(solicitanteId: String, inventarioId: String): List<ResultadoMiembro> {
        permisos.exigirAdmin(solicitanteId, inventarioId)
        return membresias.listarPorInventario(inventarioId).sortedBy { it.creadaEn }.mapNotNull { m ->
            usuarios.buscarPorId(m.usuarioId)?.let { miembro(it, m) }
        }
    }

    override fun anadir(comando: ComandoAnadirMiembro): ResultadoMiembro {
        permisos.exigirAdmin(comando.solicitanteId, comando.inventarioId)
        exigirRolAsignable(comando.rol)
        val usuario = usuarios.buscarPorCorreo(ReglasCredenciales.normalizarCorreo(comando.correo))
            ?: throw NoEncontrado(CodigosCuentas.USUARIO_NO_ENCONTRADO, "No existe una cuenta con ese correo")
        if (usuario.estado == EstadoUsuario.PENDIENTE) {
            throw Conflicto(CodigosCuentas.CUENTA_PENDIENTE, "La cuenta está pendiente: primero hay que aprobarla")
        }
        val nueva = Membresia(
            UUID.randomUUID().toString(), usuario.id, comando.inventarioId,
            comando.rol, comando.solicitanteId, reloj.instant(),
        )
        if (! membresias.crear(nueva)) throw Conflicto(CodigosCuentas.YA_ES_MIEMBRO, "La cuenta ya es miembro")
        return miembro(usuario, nueva)
    }

    override fun cambiarRol(comando: ComandoCambiarRol): ResultadoMiembro {
        permisos.exigirAdmin(comando.solicitanteId, comando.inventarioId)
        exigirRolAsignable(comando.rol)
        if (comando.usuarioId == comando.solicitanteId) {
            throw ErrorValidacion(
                CodigosCuentas.NO_PUEDE_CAMBIAR_SU_ROL,
                "No puedes cambiar tu propio rol",
                listOf("usuarioId")
            )
        }
        val actual = membresias.buscar(comando.usuarioId, comando.inventarioId)
            ?: throw NoEncontrado(CodigosCuentas.MIEMBRO_NO_ENCONTRADO, "La cuenta no es miembro")
        if (actual.rol == Rol.ADMIN) {
            throw ErrorValidacion(
                CodigosCuentas.NO_PUEDE_CAMBIAR_SU_ROL,
                "No se puede cambiar el rol del Admin",
                listOf("usuarioId")
            )
        }
        val usuario = usuarios.buscarPorId(comando.usuarioId)
            ?: throw NoEncontrado(CodigosCuentas.USUARIO_NO_ENCONTRADO, "La cuenta no existe")
        membresias.cambiarRol(comando.usuarioId, comando.inventarioId, comando.rol)
        return miembro(usuario, actual.copy(rol = comando.rol))
    }

    override fun retirar(comando: ComandoRetirarMiembro) {
        permisos.exigirAdmin(comando.solicitanteId, comando.inventarioId)
        val actual = membresias.buscar(comando.usuarioId, comando.inventarioId)
            ?: throw NoEncontrado(CodigosCuentas.MIEMBRO_NO_ENCONTRADO, "La cuenta no es miembro")
        if (actual.rol == Rol.ADMIN) {
            throw ErrorValidacion(
                CodigosCuentas.NO_PUEDE_RETIRAR_AL_ADMIN,
                "No se puede retirar al Admin",
                listOf("usuarioId")
            )
        }
        membresias.eliminar(comando.usuarioId, comando.inventarioId)
    }

    private fun exigirRolAsignable(rol: Rol) {
        if (rol == Rol.ADMIN) {
            throw ErrorValidacion(CodigosCuentas.ROL_NO_VALIDO, "El rol debe ser Editor o Lector", listOf("rol"))
        }
    }
}
