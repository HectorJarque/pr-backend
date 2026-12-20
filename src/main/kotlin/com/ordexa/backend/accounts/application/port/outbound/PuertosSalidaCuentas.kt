package com.ordexa.backend.accounts.application.port.outbound

import com.ordexa.backend.accounts.domain.model.CorreoAutorizado
import com.ordexa.backend.accounts.domain.model.Inventario
import com.ordexa.backend.accounts.domain.model.Membresia
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.accounts.domain.model.Usuario
import java.time.Instant

/** Las operaciones `crear` y `agregar` devuelven false si el elemento ya existe, sin lanzar error. */
interface RepositorioUsuarios {
    fun buscarPorCorreo(correo: String): Usuario?
    fun buscarPorId(id: String): Usuario?
    fun crear(usuario: Usuario): Boolean
    fun listarPendientes(): List<Usuario>
    fun activar(id: String): Boolean
}

interface RepositorioListaAutorizada {
    fun contiene(correo: String): Boolean
    fun agregar(autorizado: CorreoAutorizado): Boolean
}

interface RepositorioInventarios {
    fun buscarPorId(id: String): Inventario?
    fun buscarPorAdmin(adminId: String): Inventario?
    fun crear(inventario: Inventario): Boolean
}

interface RepositorioMembresias {
    fun buscar(usuarioId: String, inventarioId: String): Membresia?
    fun listarPorUsuario(usuarioId: String): List<Membresia>
    fun listarPorInventario(inventarioId: String): List<Membresia>
    fun crear(membresia: Membresia): Boolean
    fun cambiarRol(usuarioId: String, inventarioId: String, rol: Rol): Boolean
    fun eliminar(usuarioId: String, inventarioId: String): Boolean
}

interface CifradorContrasenas {
    fun cifrar(contrasena: String): String
    fun coincide(contrasena: String, hash: String): Boolean
}

data class TokenEmitido(val token: String, val expiraEn: Instant) {
    override fun toString() = "TokenEmitido(token=***, expiraEn=$expiraEn)"
}

interface EmisorToken {
    fun emitir(usuarioId: String): TokenEmitido
}
