package com.ordexa.backend.accounts.application

import com.ordexa.backend.accounts.application.command.ComandoLogin
import com.ordexa.backend.accounts.domain.exception.CodigosCuentas
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.shared.domain.exception.DemasiadasPeticiones
import com.ordexa.backend.shared.domain.exception.NoAutenticado
import com.ordexa.backend.shared.domain.exception.SinPermiso
import com.ordexa.backend.support.Escenario
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ServicioSesionTest {
    private val e = Escenario()
    private val correo = "test.user@example.com"
    private val buena = Escenario.CONTRASENA
    private val mala = "contrasena-erronea"

    private fun login(c: String = correo, p: String = buena) = e.sesion.iniciar(ComandoLogin(c, p))
    private fun fallar(c: String = correo, p: String = mala) = assertFailsWith<NoAutenticado> { login(c, p) }

    @Test
    fun `RF-04 credenciales correctas de una cuenta ACTIVA devuelven un token`() {
        val usuario = e.usuario(correo)
        val r = login()
        assertEquals(usuario.id, r.usuarioId)
        assertTrue(r.token.isNotBlank())
        assertTrue(r.expiraEn.isAfter(e.reloj.instant()))
    }

    @Test
    fun `RF-04 el correo del login se normaliza`() {
        e.usuario(correo)
        login("  TEST.User@Example.com ")
    }

    @Test
    fun `RF-04 contrasena incorrecta da 401`() {
        e.usuario(correo)
        assertEquals(CodigosCuentas.CREDENCIALES_INCORRECTAS, fallar().codigo)
    }

    @Test
    fun `RF-04 correo inexistente da exactamente el mismo error que contrasena incorrecta`() {
        e.usuario(correo)
        val conCorreoReal = fallar(correo, mala)
        val conCorreoInexistente = fallar("nadie@example.com", mala)
        assertEquals(conCorreoReal.codigo, conCorreoInexistente.codigo)
        assertEquals(conCorreoReal.message, conCorreoInexistente.message)
    }

    @Test
    fun `RF-04 una contrasena de mas de 72 bytes se trata como incorrecta`() {
        e.usuario(correo)
        fallar(p = "a".repeat(500))
    }

    @Test
    fun `RF-02 una cuenta PENDIENTE con la contrasena correcta recibe 403`() {
        e.usuario(correo, estado = EstadoUsuario.PENDIENTE)
        assertEquals(CodigosCuentas.CUENTA_PENDIENTE, assertFailsWith<SinPermiso> { login() }.codigo)
    }

    @Test
    fun `RF-02 una cuenta PENDIENTE con la contrasena incorrecta recibe 401 sin revelar el estado`() {
        e.usuario(correo, estado = EstadoUsuario.PENDIENTE)
        assertEquals(CodigosCuentas.CREDENCIALES_INCORRECTAS, fallar().codigo)
    }

    @Test
    fun `RNF-05 cuatro fallos y despues el login correcto entra`() {
        e.usuario(correo)
        repeat(4) { fallar() }
        login()
    }

    @Test
    fun `RNF-05 tras cinco fallos el siguiente intento da 429 incluso con la contrasena correcta`() {
        e.usuario(correo)
        repeat(5) { fallar() }
        val error = assertFailsWith<DemasiadasPeticiones> { login() }
        assertEquals(CodigosCuentas.DEMASIADOS_INTENTOS, error.codigo)
        assertTrue(error.segundosEspera > 0)
    }

    @Test
    fun `RNF-05 pasada la ventana de 15 minutos se puede volver a entrar`() {
        e.usuario(correo)
        repeat(5) { fallar() }
        e.reloj.avanzar(Duration.ofMinutes(15))
        login()
    }

    @Test
    fun `RNF-05 un correo inexistente tambien se bloquea para no revelar si existe`() {
        repeat(5) { fallar("nadie@example.com") }
        assertFailsWith<DemasiadasPeticiones> { login("nadie@example.com") }
    }

    @Test
    fun `RNF-05 un login correcto reinicia el contador`() {
        e.usuario(correo)
        repeat(4) { fallar() }
        login()
        repeat(4) { fallar() }
        login()
    }

    @Test
    fun `RNF-05 el bloqueo de un correo no afecta a otro`() {
        e.usuario(correo)
        e.usuario("otro.test@example.com")
        repeat(5) { fallar() }
        login("otro.test@example.com")
    }
}
