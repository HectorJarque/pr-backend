package com.ordexa.backend.accounts.application

import com.ordexa.backend.accounts.application.command.ComandoAnadirMiembro
import com.ordexa.backend.accounts.application.command.ComandoCambiarRol
import com.ordexa.backend.accounts.application.command.ComandoRetirarMiembro
import com.ordexa.backend.accounts.domain.exception.CodigosCuentas
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.NoEncontrado
import com.ordexa.backend.shared.domain.exception.SinPermiso
import com.ordexa.backend.support.Escenario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ServicioMiembrosTest {
    private val e = Escenario()
    private val planta1 = e.admin("admin.uno@example.com", "Planta 1")
    private val planta2 = e.admin("admin.dos@example.com", "Planta 2")
    private val admin1 = planta1.first
    private val inv1 = planta1.second
    private val admin2 = planta2.first
    private val inv2 = planta2.second

    private fun anadir(solicitante: String, inventario: String, correo: String, rol: Rol = Rol.EDITOR) =
        e.miembros.anadir(ComandoAnadirMiembro(solicitante, inventario, correo, rol))

    @Test
    fun `RF-05 el Admin anade una cuenta activa a su inventario con un rol`() {
        val persona = e.usuario("persona.test@example.com")
        val r = anadir(admin1.id, inv1.id, "persona.test@example.com", Rol.LECTOR)
        assertEquals(Rol.LECTOR, r.rol)
        assertEquals(Rol.LECTOR, e.membresia.rolEn(persona.id, inv1.id))
    }

    @Test
    fun `RF-05 una cuenta puede estar en dos inventarios con roles independientes`() {
        val persona = e.usuario("persona.test@example.com")
        anadir(admin1.id, inv1.id, "persona.test@example.com", Rol.EDITOR)
        anadir(admin2.id, inv2.id, "persona.test@example.com", Rol.LECTOR)
        assertEquals(Rol.EDITOR, e.membresia.rolEn(persona.id, inv1.id))
        assertEquals(Rol.LECTOR, e.membresia.rolEn(persona.id, inv2.id))
        assertEquals(2, e.misInventarios.listar(persona.id).size)
    }

    @Test
    fun `RF-05 anadir a alguien que ya es miembro da 409`() {
        e.usuario("persona.test@example.com")
        anadir(admin1.id, inv1.id, "persona.test@example.com")
        assertEquals(
            CodigosCuentas.YA_ES_MIEMBRO,
            assertFailsWith<Conflicto> { anadir(admin1.id, inv1.id, "persona.test@example.com") }.codigo
        )
    }

    @Test
    fun `RF-05 anadir una cuenta PENDIENTE da 409`() {
        e.usuario("pendiente.test@example.com", estado = EstadoUsuario.PENDIENTE)
        assertEquals(
            CodigosCuentas.CUENTA_PENDIENTE,
            assertFailsWith<Conflicto> { anadir(admin1.id, inv1.id, "pendiente.test@example.com") }.codigo
        )
    }

    @Test
    fun `RF-05 anadir un correo sin cuenta da 404`() {
        assertFailsWith<NoEncontrado> { anadir(admin1.id, inv1.id, "nadie@example.com") }
    }

    @Test
    fun `RF-05 no se puede asignar el rol Admin`() {
        e.usuario("persona.test@example.com")
        val error =
            assertFailsWith<ErrorValidacion> { anadir(admin1.id, inv1.id, "persona.test@example.com", Rol.ADMIN) }
        assertEquals(listOf("rol"), error.campos)
    }

    @Test
    fun `RF-05 un Editor o un Lector recibe 403 al gestionar miembros`() {
        val editor = e.miembro(inv1, "editor.test@example.com", Rol.EDITOR)
        val lector = e.miembro(inv1, "lector.test@example.com", Rol.LECTOR)
        e.usuario("persona.test@example.com")
        for (quien in listOf(editor, lector)) {
            assertFailsWith<SinPermiso> { anadir(quien.id, inv1.id, "persona.test@example.com") }
            assertFailsWith<SinPermiso> { e.miembros.listar(quien.id, inv1.id) }
            assertFailsWith<SinPermiso> {
                e.miembros.cambiarRol(
                    ComandoCambiarRol(
                        quien.id,
                        inv1.id,
                        editor.id,
                        Rol.LECTOR
                    )
                )
            }
            assertFailsWith<SinPermiso> { e.miembros.retirar(ComandoRetirarMiembro(quien.id, inv1.id, lector.id)) }
        }
    }

    @Test
    fun `RF-14 el Admin de un inventario recibe 404 al tocar los miembros de otro`() {
        e.usuario("persona.test@example.com")
        assertFailsWith<NoEncontrado> { anadir(admin1.id, inv2.id, "persona.test@example.com") }
        assertFailsWith<NoEncontrado> { e.miembros.listar(admin1.id, inv2.id) }
        assertFailsWith<NoEncontrado> { e.miembros.retirar(ComandoRetirarMiembro(admin1.id, inv2.id, admin2.id)) }
    }

    @Test
    fun `RF-05 el listado muestra los miembros con su correo y su rol`() {
        e.miembro(inv1, "editor.test@example.com", Rol.EDITOR)
        val lista = e.miembros.listar(admin1.id, inv1.id)
        assertEquals(
            setOf("admin.uno@example.com" to Rol.ADMIN, "editor.test@example.com" to Rol.EDITOR),
            lista.map { it.correo to it.rol }.toSet()
        )
    }

    @Test
    fun `RF-05 el Admin cambia el rol de un miembro`() {
        val editor = e.miembro(inv1, "editor.test@example.com", Rol.EDITOR)
        val r = e.miembros.cambiarRol(ComandoCambiarRol(admin1.id, inv1.id, editor.id, Rol.LECTOR))
        assertEquals(Rol.LECTOR, r.rol)
        assertEquals(Rol.LECTOR, e.membresia.rolEn(editor.id, inv1.id))
    }

    @Test
    fun `RF-05 el Admin no puede cambiar su propio rol ni asignar Admin`() {
        val editor = e.miembro(inv1, "editor.test@example.com", Rol.EDITOR)
        assertEquals(
            CodigosCuentas.NO_PUEDE_CAMBIAR_SU_ROL,
            assertFailsWith<ErrorValidacion> {
                e.miembros.cambiarRol(
                    ComandoCambiarRol(
                        admin1.id,
                        inv1.id,
                        admin1.id,
                        Rol.LECTOR
                    )
                )
            }.codigo,
        )
        assertFailsWith<ErrorValidacion> {
            e.miembros.cambiarRol(
                ComandoCambiarRol(
                    admin1.id,
                    inv1.id,
                    editor.id,
                    Rol.ADMIN
                )
            )
        }
    }

    @Test
    fun `RF-05 cambiar el rol de quien no es miembro da 404`() {
        val ajeno = e.usuario("ajeno.test@example.com")
        assertFailsWith<NoEncontrado> {
            e.miembros.cambiarRol(
                ComandoCambiarRol(
                    admin1.id,
                    inv1.id,
                    ajeno.id,
                    Rol.LECTOR
                )
            )
        }
    }

    @Test
    fun `RF-05 el Admin retira el acceso a un miembro`() {
        val editor = e.miembro(inv1, "editor.test@example.com", Rol.EDITOR)
        e.miembros.retirar(ComandoRetirarMiembro(admin1.id, inv1.id, editor.id))
        assertNull(e.membresia.rolEn(editor.id, inv1.id))
    }

    @Test
    fun `RF-05 no se puede retirar al Admin del inventario`() {
        val error = assertFailsWith<ErrorValidacion> {
            e.miembros.retirar(
                ComandoRetirarMiembro(
                    admin1.id,
                    inv1.id,
                    admin1.id
                )
            )
        }
        assertEquals(CodigosCuentas.NO_PUEDE_RETIRAR_AL_ADMIN, error.codigo)
    }
}
