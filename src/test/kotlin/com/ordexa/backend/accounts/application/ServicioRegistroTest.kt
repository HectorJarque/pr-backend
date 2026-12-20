package com.ordexa.backend.accounts.application

import com.ordexa.backend.accounts.application.command.ComandoRegistro
import com.ordexa.backend.accounts.domain.exception.CodigosCuentas
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.support.Escenario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ServicioRegistroTest {
    private val e = Escenario()
    private val correo = "test.user@example.com"
    private val contrasena = "contrasena-valida"

    private fun registrar(c: String = correo, p: String = contrasena) = e.registro.registrar(ComandoRegistro(c, p))

    @Test
    fun `RF-01 un correo y una contrasena validos crean la cuenta en estado PENDIENTE`() {
        val r = registrar()
        assertEquals(EstadoUsuario.PENDIENTE, r.estado)
        assertEquals(correo, r.correo)
        assertNotNull(e.usuarios.buscarPorId(r.id))
    }

    @Test
    fun `RF-01 el correo se guarda en minusculas y sin espacios`() {
        registrar("  Test.User@Example.COM ")
        assertNotNull(e.usuarios.buscarPorCorreo(correo))
    }

    @Test
    fun `RF-01 un correo con formato invalido da error de validacion`() {
        for (malo in listOf("sin-arroba", "a@b", "@example.com", "a b@example.com", "")) {
            val error = assertFailsWith<ErrorValidacion>(malo) { registrar(malo) }
            assertEquals(CodigosCuentas.DATOS_NO_VALIDOS, error.codigo)
            assertEquals(listOf("correo"), error.campos)
        }
    }

    @Test
    fun `RF-01 una contrasena de menos de 8 caracteres da error de validacion`() {
        val error = assertFailsWith<ErrorValidacion> { registrar(p = "1234567") }
        assertEquals(listOf("contrasena"), error.campos)
        registrar(p = "12345678")
    }

    @Test
    fun `RF-01 una contrasena de mas de 72 bytes da error de validacion`() {
        assertFailsWith<ErrorValidacion> { registrar(p = "a".repeat(73)) }
        assertFailsWith<ErrorValidacion> { registrar(p = "ñ".repeat(37)) }
        registrar(p = "a".repeat(72))
    }

    @Test
    fun `RF-01 si fallan el correo y la contrasena se indican los dos campos`() {
        val error = assertFailsWith<ErrorValidacion> { registrar("malo", "corta") }
        assertEquals(listOf("correo", "contrasena"), error.campos)
    }

    @Test
    fun `RF-01 un correo ya registrado da conflicto, tambien con otras mayusculas`() {
        registrar()
        assertEquals(CodigosCuentas.CORREO_YA_REGISTRADO, assertFailsWith<Conflicto> { registrar() }.codigo)
        assertFailsWith<Conflicto> { registrar("TEST.USER@example.com") }
        assertEquals(1, e.usuarios.contar())
    }

    @Test
    fun `RF-01 un registro fallido no crea ninguna cuenta`() {
        assertFailsWith<ErrorValidacion> { registrar(p = "corta") }
        assertEquals(0, e.usuarios.contar())
    }

    @Test
    fun `RNF-01 se guarda el hash y nunca la contrasena original`() {
        val r = registrar()
        val guardado = e.usuarios.buscarPorId(r.id) !!
        assertNotEquals(contrasena, guardado.hashContrasena)
        assertEquals(e.cifrador.cifrar(contrasena), guardado.hashContrasena)
        assertTrue(! r.toString().contains(contrasena))
    }
}
