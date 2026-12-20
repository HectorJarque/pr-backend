package com.ordexa.backend.accounts.application

import com.ordexa.backend.accounts.application.command.AdminSemilla
import com.ordexa.backend.accounts.application.command.ComandoLogin
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.shared.domain.exception.ErrorConfiguracion
import com.ordexa.backend.support.Escenario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ServicioSemillaTest {
    private val e = Escenario()
    private val correo = "admin.test@example.com"
    private val admin = AdminSemilla(correo, "contrasena-semilla-1", "Inventario uno")

    @Test
    fun `RF-08 con la base vacia se crea el Admin ACTIVO, autorizado, con su inventario y su membresia`() {
        val r = e.semilla.sembrar(listOf(admin))
        assertEquals(1, r.creados)
        val usuario = e.usuarios.buscarPorCorreo(correo) !!
        assertEquals(EstadoUsuario.ACTIVA, usuario.estado)
        assertTrue(e.autorizados.contiene(correo))
        val inventario = e.inventarios.buscarPorAdmin(usuario.id) !!
        assertEquals("Inventario uno", inventario.nombre)
        assertEquals(Rol.ADMIN, e.membresia.rolEn(usuario.id, inventario.id))
    }

    @Test
    fun `RF-08 el Admin sembrado puede iniciar sesion`() {
        e.semilla.sembrar(listOf(admin))
        e.sesion.iniciar(ComandoLogin(correo, "contrasena-semilla-1"))
    }

    @Test
    fun `RF-08 ejecutar la semilla dos veces no duplica Admin, inventarios ni membresias`() {
        e.semilla.sembrar(listOf(admin))
        val segunda = e.semilla.sembrar(listOf(admin))
        assertEquals(0, segunda.creados)
        assertEquals(1, segunda.existentes)
        assertEquals(1, e.usuarios.contar())
        assertEquals(1, e.autorizados.contar())
        assertEquals(1, e.inventarios.contar())
        assertEquals(1, e.membresias.contar())
    }

    @Test
    fun `RF-08 repetir la semilla no cambia la contrasena de un Admin existente`() {
        e.semilla.sembrar(listOf(admin))
        e.semilla.sembrar(listOf(admin.copy(contrasena = "otra-contrasena-2")))
        e.sesion.iniciar(ComandoLogin(correo, "contrasena-semilla-1"))
    }

    @Test
    fun `RF-08 sin contrasena configurada falla con un mensaje claro y no crea ninguna cuenta`() {
        val sinContrasena = AdminSemilla("otro.admin@example.com", "", "Inventario dos")
        val error = assertFailsWith<ErrorConfiguracion> { e.semilla.sembrar(listOf(admin, sinContrasena)) }
        assertTrue(error.message !!.contains("otro.admin@example.com"))
        assertEquals(0, e.usuarios.contar())
        assertEquals(0, e.inventarios.contar())
        assertEquals(0, e.autorizados.contar())
    }

    @Test
    fun `RF-08 una contrasena inicial demasiado corta tambien falla sin crear nada`() {
        assertFailsWith<ErrorConfiguracion> {
            e.semilla.sembrar(
                listOf(
                    admin,
                    admin.copy(correo = "x@example.com", contrasena = "corta")
                )
            )
        }
        assertEquals(0, e.usuarios.contar())
    }

    @Test
    fun `RF-08 la semilla no crea cuentas con contrasena por defecto`() {
        assertFailsWith<ErrorConfiguracion> { e.semilla.sembrar(listOf(admin.copy(contrasena = "   "))) }
        assertEquals(0, e.usuarios.contar())
    }

    @Test
    fun `RF-08 dos Admin crean dos inventarios distintos`() {
        e.semilla.sembrar(
            listOf(
                admin,
                AdminSemilla("admin.dos@example.com", "contrasena-semilla-2", "Inventario dos")
            )
        )
        assertEquals(2, e.inventarios.contar())
        assertEquals(2, e.membresias.contar())
    }

    @Test
    fun `RF-08 una cuenta PENDIENTE existente con el correo del Admin pasa a ACTIVA`() {
        e.usuario(correo, estado = EstadoUsuario.PENDIENTE, autorizado = false)
        e.semilla.sembrar(listOf(admin))
        assertEquals(EstadoUsuario.ACTIVA, e.usuarios.buscarPorCorreo(correo) !!.estado)
    }
}
