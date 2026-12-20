package com.ordexa.backend.accounts.application

import com.ordexa.backend.accounts.application.command.ComandoAprobacion
import com.ordexa.backend.accounts.domain.exception.CodigosCuentas
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Membresia
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.NoEncontrado
import com.ordexa.backend.shared.domain.exception.SinPermiso
import com.ordexa.backend.support.Escenario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServicioAprobacionTest {
    private val e = Escenario()
    private val adminYInventario = e.admin("admin.test@example.com")
    private val admin = adminYInventario.first
    private val inventario = adminYInventario.second

    private fun pendiente(correo: String = "editor.test@example.com", autorizado: Boolean = true) =
        e.usuario(correo, estado = EstadoUsuario.PENDIENTE, autorizado = autorizado)

    private fun aprobar(
        usuarioId: String,
        rol: Rol = Rol.EDITOR,
        solicitante: String = admin.id,
        inv: String = inventario.id
    ) =
        e.aprobacion.aprobar(ComandoAprobacion(solicitante, usuarioId, inv, rol))

    @Test
    fun `RF-03 un Admin aprueba una cuenta autorizada, que pasa a ACTIVA y recibe una membresia con el rol elegido`() {
        val usuario = pendiente()
        val r = aprobar(usuario.id, Rol.EDITOR)
        assertEquals(EstadoUsuario.ACTIVA, e.usuarios.buscarPorId(usuario.id) !!.estado)
        assertEquals(Rol.EDITOR, e.membresia.rolEn(usuario.id, inventario.id))
        assertEquals(Rol.EDITOR, r.rol)
        assertEquals(inventario.id, r.inventarioId)
    }

    @Test
    fun `RF-03 un correo fuera de la lista autorizada no se puede aprobar y sigue PENDIENTE`() {
        val usuario = pendiente(autorizado = false)
        val error = assertFailsWith<Conflicto> { aprobar(usuario.id) }
        assertEquals(CodigosCuentas.CORREO_NO_AUTORIZADO, error.codigo)
        assertEquals(EstadoUsuario.PENDIENTE, e.usuarios.buscarPorId(usuario.id) !!.estado)
        assertNull(e.membresia.rolEn(usuario.id, inventario.id))
    }

    @Test
    fun `RF-03 no se puede aprobar con el rol Admin`() {
        val usuario = pendiente()
        val error = assertFailsWith<ErrorValidacion> { aprobar(usuario.id, Rol.ADMIN) }
        assertEquals(listOf("rol"), error.campos)
        assertEquals(EstadoUsuario.PENDIENTE, e.usuarios.buscarPorId(usuario.id) !!.estado)
    }

    @Test
    fun `RF-03 quien no es Admin de ningun inventario recibe 403`() {
        val usuario = pendiente()
        val intruso = e.usuario("intruso.test@example.com")
        assertFailsWith<SinPermiso> { aprobar(usuario.id, solicitante = intruso.id) }
    }

    @Test
    fun `RF-03 un Editor o un Lector del inventario recibe 403`() {
        val usuario = pendiente()
        val editor = e.miembro(inventario, "otro.editor@example.com", Rol.EDITOR)
        val lector = e.miembro(inventario, "otro.lector@example.com", Rol.LECTOR)
        assertFailsWith<SinPermiso> { aprobar(usuario.id, solicitante = editor.id) }
        assertFailsWith<SinPermiso> { aprobar(usuario.id, solicitante = lector.id) }
    }

    @Test
    fun `RF-03 el Admin de otro inventario no puede aprobar en un inventario ajeno`() {
        val usuario = pendiente()
        val (otroAdmin, _) = e.admin("otro.admin@example.com")
        assertFailsWith<SinPermiso> { aprobar(usuario.id, solicitante = otroAdmin.id) }
    }

    @Test
    fun `RF-03 una cuenta inexistente da 404 y una que ya esta ACTIVA da 409`() {
        assertFailsWith<NoEncontrado> { aprobar("no-existe") }
        val activa = e.usuario("activa.test@example.com")
        assertEquals(CodigosCuentas.CUENTA_NO_PENDIENTE, assertFailsWith<Conflicto> { aprobar(activa.id) }.codigo)
    }

    @Test
    fun `RF-03 repetir una aprobacion interrumpida es seguro`() {
        val usuario = pendiente()
        e.membresias.crear(
            Membresia("m1", usuario.id, inventario.id, Rol.LECTOR, admin.id, e.reloj.instant()),
        )
        val r = aprobar(usuario.id, Rol.LECTOR)
        assertEquals(EstadoUsuario.ACTIVA, e.usuarios.buscarPorId(usuario.id) !!.estado)
        assertEquals(1, e.membresias.listarPorUsuario(usuario.id).size)
        assertEquals(Rol.LECTOR, r.rol)
    }

    @Test
    fun `RF-03 el listado de cuentas pendientes solo lo ve un Admin`() {
        val uno = pendiente("uno.test@example.com")
        val dos = pendiente("dos.test@example.com")
        e.usuario("activa.test@example.com")
        val lista = e.aprobacion.listar(admin.id)
        assertEquals(setOf(uno.id, dos.id), lista.map { it.id }.toSet())
        val editor = e.miembro(inventario, "otro.editor@example.com", Rol.EDITOR)
        assertFailsWith<SinPermiso> { e.aprobacion.listar(editor.id) }
        assertFailsWith<SinPermiso> { e.aprobacion.listar(uno.id) }
    }

    @Test
    fun `RF-03 sin cuentas pendientes el listado esta vacio`() {
        assertTrue(e.aprobacion.listar(admin.id).isEmpty())
    }

    @Test
    fun `RF-03 una cuenta aprobada ya no aparece como pendiente`() {
        val usuario = pendiente()
        aprobar(usuario.id)
        assertTrue(e.aprobacion.listar(admin.id).none { it.id == usuario.id })
        assertNotNull(e.usuarios.buscarPorId(usuario.id))
    }
}
