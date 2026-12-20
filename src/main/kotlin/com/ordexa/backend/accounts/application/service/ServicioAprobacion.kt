package com.ordexa.backend.accounts.application.service

import com.ordexa.backend.accounts.application.command.ComandoAprobacion
import com.ordexa.backend.accounts.application.dto.ResultadoCuentaPendiente
import com.ordexa.backend.accounts.application.dto.ResultadoMiembro
import com.ordexa.backend.accounts.application.mapper.aCuentaPendiente
import com.ordexa.backend.accounts.application.mapper.miembro
import com.ordexa.backend.accounts.application.port.inbound.AprobarCuenta
import com.ordexa.backend.accounts.application.port.inbound.ListarCuentasPendientes
import com.ordexa.backend.accounts.application.port.outbound.RepositorioListaAutorizada
import com.ordexa.backend.accounts.application.port.outbound.RepositorioMembresias
import com.ordexa.backend.accounts.application.port.outbound.RepositorioUsuarios
import com.ordexa.backend.accounts.domain.exception.CodigosCuentas
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Membresia
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.NoEncontrado
import com.ordexa.backend.shared.domain.exception.SinPermiso
import java.time.Clock
import java.util.UUID

/**
 * Aprobar una cuenta crea primero la membresía y después activa la cuenta. Si falla a medias, repetir la
 * aprobación es seguro, porque MongoDB sin réplicas no permite transacciones entre colecciones.
 */
class ServicioAprobacion(
    private val usuarios: RepositorioUsuarios,
    private val autorizados: RepositorioListaAutorizada,
    private val membresias: RepositorioMembresias,
    private val reloj: Clock,
) : AprobarCuenta, ListarCuentasPendientes {

    override fun listar(solicitanteId: String): List<ResultadoCuentaPendiente> {
        if (membresias.listarPorUsuario(solicitanteId).none { it.rol == Rol.ADMIN }) {
            throw SinPermiso(CodigosCuentas.NO_ES_ADMIN, "Solo un Admin puede ver las cuentas pendientes")
        }
        return usuarios.listarPendientes().map { it.aCuentaPendiente() }
    }

    override fun aprobar(comando: ComandoAprobacion): ResultadoMiembro {
        if (membresias.buscar(comando.solicitanteId, comando.inventarioId)?.rol != Rol.ADMIN) {
            throw SinPermiso(CodigosCuentas.NO_ES_ADMIN, "Solo el Admin del inventario puede aprobar cuentas")
        }
        if (comando.rol == Rol.ADMIN) {
            throw ErrorValidacion(CodigosCuentas.ROL_NO_VALIDO, "El rol debe ser Editor o Lector", listOf("rol"))
        }
        val usuario = usuarios.buscarPorId(comando.usuarioId)
            ?: throw NoEncontrado(CodigosCuentas.USUARIO_NO_ENCONTRADO, "La cuenta no existe")
        if (usuario.estado != EstadoUsuario.PENDIENTE) {
            throw Conflicto(CodigosCuentas.CUENTA_NO_PENDIENTE, "La cuenta no está pendiente")
        }
        if (! autorizados.contiene(usuario.correo)) {
            throw Conflicto(CodigosCuentas.CORREO_NO_AUTORIZADO, "El correo no está en la lista autorizada")
        }
        val nueva = Membresia(
            UUID.randomUUID().toString(), usuario.id, comando.inventarioId,
            comando.rol, comando.solicitanteId, reloj.instant(),
        )
        val aplicada =
            if (membresias.crear(nueva)) nueva else membresias.buscar(usuario.id, comando.inventarioId) ?: nueva
        usuarios.activar(usuario.id)
        return miembro(usuario, aplicada)
    }
}
