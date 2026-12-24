package com.ordexa.backend.inventory.application

import com.ordexa.backend.inventory.application.command.ComandoCrearObjeto
import com.ordexa.backend.inventory.application.command.ComandoEditarObjeto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.NoEncontrado
import com.ordexa.backend.shared.domain.exception.SinPermiso
import com.ordexa.backend.support.EscenarioInventario
import com.ordexa.backend.support.EscenarioInventario.Companion.ADMIN
import com.ordexa.backend.support.EscenarioInventario.Companion.EDITOR
import com.ordexa.backend.support.EscenarioInventario.Companion.INVENTARIO
import com.ordexa.backend.support.EscenarioInventario.Companion.LECTOR
import java.math.BigDecimal
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class ServicioObjetosTest {
    private val e = EscenarioInventario()

    private fun listar(texto: String? = null, pagina: Int? = null, tamano: Int? = null) =
        e.servicio.listar(LECTOR, INVENTARIO, texto, null, pagina, tamano)

    private fun editar(id: String, campo: String, usuario: String = EDITOR, nombre: String? = null) =
        e.servicio.editar(ComandoEditarObjeto(usuario, INVENTARIO, id, setOf(campo), nombre = nombre))

    @Test
    fun `RF-21 las categorias salen ordenadas y sin repetir por mayusculas o tildes`() {
        listOf("Tornillería", "cables", "tornilleria", null).forEach { e.crear(categoria = it) }

        assertEquals(listOf("cables", "Tornillería"), e.servicio.categorias(LECTOR, INVENTARIO))
    }

    @Test
    fun `RF-21 quien no es miembro no ve las categorias`() {
        assertFailsWith<RuntimeException> { e.servicio.categorias("AJENO", INVENTARIO) }
    }

    @Test
    fun `RF-09 dos objetos tienen identificadores distintos`() {
        assertNotEquals(e.crear().id, e.crear().id)
    }

    @Test
    fun `RF-09 datos no validos indican cada campo`() {
        val error = assertFailsWith<ErrorValidacion> {
            e.servicio.crear(
                ComandoCrearObjeto(
                    ADMIN, INVENTARIO, idRecibido = "x", nombre = " ", cantidad = BigDecimal("1.5"),
                    precio = BigDecimal("-1"), iva = BigDecimal("101"),
                ),
            )
        }
        assertEquals(listOf("id", "nombre", "precio", "iva", "cantidad"), error.campos)
    }

    @Test
    fun `RF-09 un Lector no crea objetos`() {
        assertFailsWith<SinPermiso> { e.crear(usuario = LECTOR) }
    }

    @Test
    fun `RF-10 editar el nombre conserva la cantidad`() {
        val objeto = e.crear(cantidad = 7)
        val editado = editar(objeto.id, "nombre", nombre = "Tuerca")
        assertEquals("Tuerca", editado.nombre)
        assertEquals(7, editado.cantidad)
    }

    @Test
    fun `RF-10 no se puede editar el id ni la cantidad`() {
        val id = e.crear().id
        listOf("id", "cantidad").forEach { campo ->
            assertEquals(listOf(campo), assertFailsWith<ErrorValidacion> { editar(id, campo) }.campos)
        }
    }

    @Test
    fun `RF-11 un id que no es UUID da error y uno inexistente no se encuentra`() {
        assertFailsWith<ErrorValidacion> { e.servicio.ficha(LECTOR, INVENTARIO, "abc") }
        assertFailsWith<NoEncontrado> { e.servicio.ficha(LECTOR, INVENTARIO, UUID.randomUUID().toString()) }
    }

    @Test
    fun `RF-14 quien no es miembro recibe no encontrado`() {
        val id = e.crear().id
        assertFailsWith<NoEncontrado> { e.servicio.ficha("OTRO", INVENTARIO, id) }
        assertFailsWith<NoEncontrado> { e.servicio.buscarEnMisInventarios("OTRO", id) }
    }

    @Test
    fun `RF-20 un miembro encuentra el objeto solo con su UUID`() {
        val id = e.crear().id
        assertEquals(INVENTARIO, e.servicio.buscarEnMisInventarios(LECTOR, id).inventarioId)
    }

    @Test
    fun `RF-21 busca sin distinguir mayusculas ni tildes y por categoria o id`() {
        val id = e.crear("Tornillo métrico", categoria = "Fijación").id
        listOf("TORNILLO", "metrico", "fijacion", id).forEach { assertEquals(1, listar(it).total, it) }
        assertEquals(0, listar("tuerca").total)
    }

    @Test
    fun `RF-21 una busqueda de mas de 100 caracteres se rechaza`() {
        assertFailsWith<ErrorValidacion> { listar("a".repeat(101)) }
    }

    @Test
    fun `RF-22 la pagina 2 de 45 objetos va del 21 al 40`() {
        (1..45).forEach { e.crear("Objeto %02d".format(it)) }
        val pagina = listar(pagina = 2)
        assertEquals("Objeto 21", pagina.elementos.first().nombre)
        assertEquals("Objeto 40", pagina.elementos.last().nombre)
        assertEquals(0, listar(pagina = 9).elementos.size)
    }

    @Test
    fun `RF-22 un tamano fuera de rango se rechaza`() {
        listOf(0, -1, 51).forEach { assertFailsWith<ErrorValidacion> { listar(tamano = it) } }
    }

    @Test
    fun `RF-23 el Lector ve el expositor y un extrano no`() {
        e.crear()
        assertEquals(1, e.expositor.ver(LECTOR, INVENTARIO, null, null).total)
        assertFailsWith<NoEncontrado> { e.expositor.ver("OTRO", INVENTARIO, null, null) }
    }

    @Test
    fun `RF-28 el CSV neutraliza formulas y escapa comas y comillas`() {
        e.crear("=1+1")
        e.crear("Tubo, \"grande\"")
        val csv = e.exportacion.exportarCsv(ADMIN, INVENTARIO)
        assertEquals(3, csv.split("\r\n").count { it.isNotEmpty() })
        assert(csv.contains("'=1+1"))
        assert(csv.contains("\"Tubo, \"\"grande\"\"\""))
    }

    @Test
    fun `RF-28 un inventario vacio solo tiene cabecera y solo exporta el Admin`() {
        assertEquals("id,nombre,descripcion,categoria,cantidad,precio,iva\r\n", e.exportacion.exportarCsv(ADMIN, INVENTARIO))
        assertFailsWith<SinPermiso> { e.exportacion.exportarCsv(EDITOR, INVENTARIO) }
    }
}
