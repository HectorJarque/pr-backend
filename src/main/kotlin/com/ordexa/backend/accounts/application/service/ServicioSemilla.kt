package com.ordexa.backend.accounts.application.service

import com.ordexa.backend.accounts.application.command.AdminSemilla
import com.ordexa.backend.accounts.application.dto.ResultadoSemilla
import com.ordexa.backend.accounts.application.port.inbound.SembrarAdministradores
import com.ordexa.backend.accounts.application.port.outbound.CifradorContrasenas
import com.ordexa.backend.accounts.application.port.outbound.RepositorioInventarios
import com.ordexa.backend.accounts.application.port.outbound.RepositorioListaAutorizada
import com.ordexa.backend.accounts.application.port.outbound.RepositorioMembresias
import com.ordexa.backend.accounts.application.port.outbound.RepositorioUsuarios
import com.ordexa.backend.accounts.domain.model.CorreoAutorizado
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Inventario
import com.ordexa.backend.accounts.domain.model.Membresia
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.accounts.domain.model.Usuario
import com.ordexa.backend.accounts.domain.service.ReglasCredenciales
import com.ordexa.backend.shared.domain.exception.ErrorConfiguracion
import java.time.Clock
import java.util.UUID

/** Crea los Admin iniciales (RF-08). Se puede ejecutar varias veces sin duplicar nada ni cambiar contraseñas. */
class ServicioSemilla(
    private val usuarios: RepositorioUsuarios,
    private val autorizados: RepositorioListaAutorizada,
    private val inventarios: RepositorioInventarios,
    private val membresias: RepositorioMembresias,
    private val cifrador: CifradorContrasenas,
    private val reloj: Clock,
) : SembrarAdministradores {

    override fun sembrar(admins: List<AdminSemilla>): ResultadoSemilla {
        validar(admins)
        var creados = 0
        var existentes = 0
        for (admin in admins) {
            val correo = ReglasCredenciales.normalizarCorreo(admin.correo)
            autorizados.agregar(CorreoAutorizado(correo, reloj.instant()))
            val existente = usuarios.buscarPorCorreo(correo)
            val usuario = if (existente != null) {
                existentes ++
                if (existente.estado == EstadoUsuario.PENDIENTE) usuarios.activar(existente.id)
                existente
            } else {
                creados ++
                crearAdmin(correo, admin.contrasena)
            }
            val inventario =
                inventarios.buscarPorAdmin(usuario.id) ?: crearInventario(usuario.id, admin.nombreInventario)
            membresias.crear(
                Membresia(
                    UUID.randomUUID().toString(),
                    usuario.id,
                    inventario.id,
                    Rol.ADMIN,
                    usuario.id,
                    reloj.instant()
                ),
            )
        }
        return ResultadoSemilla(creados, existentes)
    }

    private fun validar(admins: List<AdminSemilla>) {
        val sinContrasena = admins.filter { it.contrasena.isBlank() }.map { it.correo }
        if (sinContrasena.isNotEmpty()) {
            throw ErrorConfiguracion("Falta la contraseña inicial de: ${sinContrasena.joinToString()}. No se crea ninguna cuenta")
        }
        val invalidos = admins.filter {
            ! ReglasCredenciales.correoValido(ReglasCredenciales.normalizarCorreo(it.correo)) ||
                    ! ReglasCredenciales.contrasenaValida(it.contrasena)
        }.map { it.correo }
        if (invalidos.isNotEmpty()) {
            throw ErrorConfiguracion("Correo o contraseña inicial no válidos para: ${invalidos.joinToString()}. No se crea ninguna cuenta")
        }
    }

    private fun crearAdmin(correo: String, contrasena: String): Usuario {
        val nuevo = Usuario(
            UUID.randomUUID().toString(),
            correo,
            cifrador.cifrar(contrasena),
            EstadoUsuario.ACTIVA,
            reloj.instant()
        )
        return if (usuarios.crear(nuevo)) nuevo else usuarios.buscarPorCorreo(correo) ?: nuevo
    }

    private fun crearInventario(adminId: String, nombre: String): Inventario {
        val nuevo = Inventario(UUID.randomUUID().toString(), adminId, nombre)
        return if (inventarios.crear(nuevo)) nuevo else inventarios.buscarPorAdmin(adminId) ?: nuevo
    }
}
