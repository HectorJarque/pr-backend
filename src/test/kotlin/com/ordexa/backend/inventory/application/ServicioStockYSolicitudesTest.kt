package com.ordexa.backend.inventory.application

import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.SinPermiso
import com.ordexa.backend.support.EscenarioInventario
import com.ordexa.backend.support.EscenarioInventario.Companion.ADMIN
import com.ordexa.backend.support.EscenarioInventario.Companion.EDITOR
import com.ordexa.backend.support.EscenarioInventario.Companion.INVENTARIO
import com.ordexa.backend.support.EscenarioInventario.Companion.LECTOR
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ServicioStockYSolicitudesTest {
    private val e = EscenarioInventario()

    private fun historialDe(objetoId: String) =
        e.consultaHistorial.listar(LECTOR, INVENTARIO, objetoId, null, null).elementos

    @Test
    fun `RF-12 el listado de solicitudes dice el correo de quien la pidio`() {
        e.solicitar(e.crear().id)

        val lista = e.solicitudes.listar(EDITOR, INVENTARIO, null)

        assertEquals("editor.test@example.com", lista.single().solicitadaPorCorreo)
    }

    @Test
    fun `RF-17 salida y entrada cambian el stock y quedan en el historial`() {
        val id = e.crear(cantidad = 10).id
        assertEquals(7, e.mover(id, "SALIDA", "3").cantidad)
        assertEquals(12, e.mover(id, "ENTRADA", "5").cantidad)
        assertEquals(listOf("ENTRADA", "SALIDA"), historialDe(id).map { it.tipo })
    }

    @Test
    fun `RF-17 una salida mayor que el stock no lo cambia`() {
        val id = e.crear(cantidad = 10).id
        assertFailsWith<Conflicto> { e.mover(id, "SALIDA", "11") }
        assertEquals(10, e.objetos.buscarPorId(id)!!.cantidad)
        assertEquals(0, historialDe(id).size)
    }

    @Test
    fun `RF-17 cantidades no validas y Lector se rechazan`() {
        val id = e.crear().id
        listOf("0", "-1", "1.5").forEach { assertFailsWith<ErrorValidacion> { e.mover(id, "SALIDA", it) } }
        assertFailsWith<SinPermiso> { e.mover(id, "SALIDA", "1", LECTOR) }
    }

    @Test
    fun `RF-12 la solicitud queda pendiente y el objeto sigue`() {
        val id = e.crear().id
        assertEquals("PENDIENTE", e.solicitar(id).estado)
        assertEquals(id, e.objetos.buscarPorId(id)!!.id)
        assertFailsWith<Conflicto> { e.solicitar(id) }
    }

    @Test
    fun `RF-12 sin motivo se rechaza y el Lector no puede ni listar`() {
        val id = e.crear().id
        listOf(null, "   ").forEach { assertFailsWith<ErrorValidacion> { e.solicitar(id, it) } }
        assertFailsWith<SinPermiso> { e.solicitar(id, usuario = LECTOR) }
        assertFailsWith<SinPermiso> { e.solicitudes.listar(LECTOR, INVENTARIO, null) }
    }

    @Test
    fun `RF-13 el Admin solicita y aprueba y el historial conserva todo`() {
        val id = e.crear().id
        e.resolver(e.solicitar(id, usuario = ADMIN).id, "APROBAR")
        assertNull(e.objetos.buscarPorId(id))
        assertEquals(listOf("ELIMINACION", "SOLICITUD_ELIMINACION"), historialDe(id).map { it.tipo })
        assertEquals("Roto", historialDe(id).first().motivo)
    }

    @Test
    fun `RF-13 rechazar conserva el objeto y no se puede resolver dos veces`() {
        val id = e.crear().id
        val solicitud = e.solicitar(id).id
        e.resolver(solicitud, "RECHAZAR")
        assertEquals(id, e.objetos.buscarPorId(id)!!.id)
        assertFailsWith<Conflicto> { e.resolver(solicitud, "APROBAR") }
    }

    @Test
    fun `RF-13 un Editor no resuelve solicitudes`() {
        val solicitud = e.solicitar(e.crear().id).id
        assertFailsWith<SinPermiso> { e.resolver(solicitud, "APROBAR", EDITOR) }
    }
}
