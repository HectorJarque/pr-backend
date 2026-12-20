package com.ordexa.backend.support

import com.ordexa.backend.accounts.application.port.outbound.CifradorContrasenas
import com.ordexa.backend.accounts.application.port.outbound.EmisorToken
import com.ordexa.backend.accounts.application.port.outbound.RepositorioInventarios
import com.ordexa.backend.accounts.application.port.outbound.RepositorioListaAutorizada
import com.ordexa.backend.accounts.application.port.outbound.RepositorioMembresias
import com.ordexa.backend.accounts.application.port.outbound.RepositorioUsuarios
import com.ordexa.backend.accounts.application.port.outbound.TokenEmitido
import com.ordexa.backend.accounts.domain.model.CorreoAutorizado
import com.ordexa.backend.accounts.domain.model.Inventario
import com.ordexa.backend.accounts.domain.model.Membresia
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.accounts.domain.model.Usuario
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.ConcurrentHashMap

class RelojMutable(@Volatile var ahora: Instant = Instant.parse("2026-12-20T10:00:00Z")) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = this
    override fun instant(): Instant = ahora
    fun avanzar(duracion: Duration) {
        ahora = ahora.plus(duracion)
    }
}

class UsuariosEnMemoria : RepositorioUsuarios {
    private val porId = ConcurrentHashMap<String, Usuario>()
    override fun buscarPorCorreo(correo: String): Usuario? = porId.values.firstOrNull { it.correo == correo }
    override fun buscarPorId(id: String): Usuario? = porId[id]
    override fun crear(usuario: Usuario): Boolean {
        if (buscarPorCorreo(usuario.correo) != null) return false
        porId[usuario.id] = usuario
        return true
    }

    override fun listarPendientes(): List<Usuario> =
        porId.values.filter { it.estado == EstadoUsuario.PENDIENTE }.sortedBy { it.creadoEn }

    override fun activar(id: String): Boolean {
        val usuario = porId[id] ?: return false
        porId[id] = usuario.copy(estado = EstadoUsuario.ACTIVA)
        return true
    }

    fun contar(): Int = porId.size
}

class ListaEnMemoria : RepositorioListaAutorizada {
    private val correos = ConcurrentHashMap.newKeySet<String>()
    override fun contiene(correo: String): Boolean = correo in correos
    override fun agregar(autorizado: CorreoAutorizado): Boolean = correos.add(autorizado.correo)
    fun contar(): Int = correos.size
}

class InventariosEnMemoria : RepositorioInventarios {
    private val porId = ConcurrentHashMap<String, Inventario>()
    override fun buscarPorId(id: String): Inventario? = porId[id]
    override fun buscarPorAdmin(adminId: String): Inventario? = porId.values.firstOrNull { it.adminId == adminId }
    override fun crear(inventario: Inventario): Boolean {
        if (buscarPorAdmin(inventario.adminId) != null) return false
        porId[inventario.id] = inventario
        return true
    }

    fun contar(): Int = porId.size
}

class MembresiasEnMemoria : RepositorioMembresias {
    private val porClave = ConcurrentHashMap<Pair<String, String>, Membresia>()
    override fun buscar(usuarioId: String, inventarioId: String): Membresia? = porClave[usuarioId to inventarioId]
    override fun listarPorUsuario(usuarioId: String): List<Membresia> =
        porClave.values.filter { it.usuarioId == usuarioId }

    override fun listarPorInventario(inventarioId: String): List<Membresia> =
        porClave.values.filter { it.inventarioId == inventarioId }

    override fun crear(membresia: Membresia): Boolean =
        porClave.putIfAbsent(membresia.usuarioId to membresia.inventarioId, membresia) == null

    override fun cambiarRol(usuarioId: String, inventarioId: String, rol: Rol): Boolean {
        val actual = porClave[usuarioId to inventarioId] ?: return false
        porClave[usuarioId to inventarioId] = actual.copy(rol = rol)
        return true
    }

    override fun eliminar(usuarioId: String, inventarioId: String): Boolean =
        porClave.remove(usuarioId to inventarioId) != null

    fun contar(): Int = porClave.size
}

class CifradorFalso : CifradorContrasenas {
    override fun cifrar(contrasena: String): String = "hash:" + contrasena.reversed()
    override fun coincide(contrasena: String, hash: String): Boolean = hash == cifrar(contrasena)
}

class EmisorTokenFalso(private val reloj: Clock) : EmisorToken {
    override fun emitir(usuarioId: String): TokenEmitido =
        TokenEmitido("token-de-$usuarioId", reloj.instant().plus(Duration.ofMinutes(60)))
}
