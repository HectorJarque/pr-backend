package com.ordexa.backend.support

import com.ordexa.backend.accounts.application.service.ServicioAprobacion
import com.ordexa.backend.accounts.application.service.ServicioMembresia
import com.ordexa.backend.accounts.application.service.ServicioMiembros
import com.ordexa.backend.accounts.application.service.ServicioMisInventarios
import com.ordexa.backend.accounts.application.service.ServicioRegistro
import com.ordexa.backend.accounts.application.service.ServicioSemilla
import com.ordexa.backend.accounts.application.service.ServicioSesion
import com.ordexa.backend.accounts.domain.model.CorreoAutorizado
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Inventario
import com.ordexa.backend.accounts.domain.model.Membresia
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.accounts.domain.model.Usuario
import com.ordexa.backend.accounts.domain.service.IntentosLogin
import java.util.UUID

/** Los servicios de cuentas conectados a repositorios en memoria, más atajos para preparar datos. */
class Escenario {
    val reloj = RelojMutable()
    val usuarios = UsuariosEnMemoria()
    val autorizados = ListaEnMemoria()
    val inventarios = InventariosEnMemoria()
    val membresias = MembresiasEnMemoria()
    val cifrador = CifradorFalso()
    val intentos = IntentosLogin(reloj)

    val registro = ServicioRegistro(usuarios, cifrador, reloj)
    val sesion = ServicioSesion(usuarios, cifrador, EmisorTokenFalso(reloj), intentos)
    val aprobacion = ServicioAprobacion(usuarios, autorizados, membresias, reloj)
    val miembros = ServicioMiembros(usuarios, membresias, reloj)
    val misInventarios = ServicioMisInventarios(membresias, inventarios)
    val membresia = ServicioMembresia(membresias)
    val semilla = ServicioSemilla(usuarios, autorizados, inventarios, membresias, cifrador, reloj)

    fun usuario(
        correo: String,
        contrasena: String = CONTRASENA,
        estado: EstadoUsuario = EstadoUsuario.ACTIVA,
        autorizado: Boolean = true,
    ): Usuario {
        val usuario =
            Usuario(UUID.randomUUID().toString(), correo, cifrador.cifrar(contrasena), estado, reloj.instant())
        usuarios.crear(usuario)
        if (autorizado) autorizados.agregar(CorreoAutorizado(correo, reloj.instant()))
        return usuario
    }

    fun admin(correo: String, nombre: String = "Inventario de prueba"): Pair<Usuario, Inventario> {
        val admin = usuario(correo)
        val inventario = Inventario(UUID.randomUUID().toString(), admin.id, nombre)
        inventarios.crear(inventario)
        membresias.crear(
            Membresia(
                UUID.randomUUID().toString(),
                admin.id,
                inventario.id,
                Rol.ADMIN,
                admin.id,
                reloj.instant()
            )
        )
        return admin to inventario
    }

    fun miembro(inventario: Inventario, correo: String, rol: Rol): Usuario {
        val usuario = usuario(correo)
        membresias.crear(
            Membresia(
                UUID.randomUUID().toString(),
                usuario.id,
                inventario.id,
                rol,
                "sistema",
                reloj.instant()
            )
        )
        return usuario
    }

    companion object {
        const val CONTRASENA = "contrasena-valida"
    }
}
