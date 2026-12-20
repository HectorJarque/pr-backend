package com.ordexa.backend.accounts.application

import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.support.Escenario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServicioMisInventariosTest {
    private val e = Escenario()

    @Test
    fun `RF-27 un usuario en dos inventarios los ve con su rol en cada uno`() {
        val planta1 = e.admin("admin.uno@example.com", "Planta 1")
        val planta2 = e.admin("admin.dos@example.com", "Planta 2")
        val persona = e.miembro(planta1.second, "persona.test@example.com", Rol.EDITOR)
        e.membresias.crear(
            com.ordexa.backend.accounts.domain.model.Membresia(
                "m2",
                persona.id,
                planta2.second.id,
                Rol.LECTOR,
                "sistema",
                e.reloj.instant()
            ),
        )
        val lista = e.misInventarios.listar(persona.id)
        assertEquals(
            setOf("Planta 1" to Rol.EDITOR, "Planta 2" to Rol.LECTOR),
            lista.map { it.nombre to it.rol }.toSet()
        )
    }

    @Test
    fun `RF-27 el Admin ve su propio inventario con el rol Admin`() {
        val (admin, inventario) = e.admin("admin.test@example.com", "Mi inventario")
        val lista = e.misInventarios.listar(admin.id)
        assertEquals(1, lista.size)
        assertEquals(inventario.id, lista[0].inventarioId)
        assertEquals(Rol.ADMIN, lista[0].rol)
    }

    @Test
    fun `RF-27 una cuenta activa sin membresias recibe una lista vacia`() {
        val sinAcceso = e.usuario("sin.acceso@example.com")
        assertTrue(e.misInventarios.listar(sinAcceso.id).isEmpty())
    }

    @Test
    fun `RF-14 un usuario no ve inventarios de los que no es miembro`() {
        val (_, inventarioAjeno) = e.admin("admin.ajeno@example.com")
        val persona = e.usuario("persona.test@example.com")
        assertTrue(e.misInventarios.listar(persona.id).none { it.inventarioId == inventarioAjeno.id })
    }

    @Test
    fun `RF-06 la consulta de rol devuelve el rol en ese inventario o null`() {
        val (admin, inventario) = e.admin("admin.test@example.com")
        val lector = e.miembro(inventario, "lector.test@example.com", Rol.LECTOR)
        assertEquals(Rol.ADMIN, e.membresia.rolEn(admin.id, inventario.id))
        assertEquals(Rol.LECTOR, e.membresia.rolEn(lector.id, inventario.id))
        assertNull(e.membresia.rolEn(lector.id, "otro-inventario"))
    }
}
