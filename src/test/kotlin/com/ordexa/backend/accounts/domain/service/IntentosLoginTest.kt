package com.ordexa.backend.accounts.domain.service

import com.ordexa.backend.support.RelojMutable
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IntentosLoginTest {
    private val reloj = RelojMutable()
    private val intentos = IntentosLogin(reloj)
    private val correo = "test.user@example.com"

    @Test
    fun `RNF-05 con cuatro fallos todavia no hay bloqueo`() {
        repeat(4) { intentos.registrarIntento(correo) }
        assertEquals(0L, intentos.segundosBloqueado(correo))
    }

    @Test
    fun `RNF-05 al quinto fallo el correo queda bloqueado`() {
        repeat(5) { intentos.registrarIntento(correo) }
        assertTrue(intentos.segundosBloqueado(correo) > 0)
    }

    @Test
    fun `RNF-05 el bloqueo termina cuando pasa la ventana de 15 minutos`() {
        repeat(5) { intentos.registrarIntento(correo) }
        reloj.avanzar(Duration.ofMinutes(14))
        assertTrue(intentos.segundosBloqueado(correo) > 0)
        reloj.avanzar(Duration.ofMinutes(1))
        assertEquals(0L, intentos.segundosBloqueado(correo))
        assertEquals(0, intentos.fallosRegistrados(correo))
    }

    @Test
    fun `RNF-05 un fallo despues de caducar la ventana empieza la cuenta de nuevo`() {
        repeat(4) { intentos.registrarIntento(correo) }
        reloj.avanzar(Duration.ofMinutes(16))
        intentos.registrarIntento(correo)
        assertEquals(1, intentos.fallosRegistrados(correo))
    }

    @Test
    fun `RNF-05 un exito reinicia el contador`() {
        repeat(4) { intentos.registrarIntento(correo) }
        intentos.registrarExito(correo)
        assertEquals(0, intentos.fallosRegistrados(correo))
    }

    @Test
    fun `RNF-05 los fallos de un correo no afectan a otro`() {
        repeat(5) { intentos.registrarIntento(correo) }
        assertEquals(0L, intentos.segundosBloqueado("otro.test@example.com"))
    }

    @Test
    fun `RNF-05 cien hilos fallando a la vez no pierden ningun fallo`() {
        val hilos = 100
        val pool = Executors.newFixedThreadPool(hilos)
        val listos = CountDownLatch(hilos)
        val salida = CountDownLatch(1)
        repeat(hilos) {
            pool.execute {
                listos.countDown()
                salida.await()
                intentos.registrarIntento(correo)
            }
        }
        assertTrue(listos.await(10, TimeUnit.SECONDS))
        salida.countDown()
        pool.shutdown()
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS))
        assertEquals(hilos, intentos.fallosRegistrados(correo))
        assertTrue(intentos.segundosBloqueado(correo) > 0)
    }

    @Test
    fun `RNF-05 cinco hilos fallando a la vez activan el bloqueo`() {
        val pool = Executors.newFixedThreadPool(5)
        val salida = CountDownLatch(1)
        repeat(5) {
            pool.execute {
                salida.await()
                intentos.registrarIntento(correo)
            }
        }
        salida.countDown()
        pool.shutdown()
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS))
        assertTrue(intentos.segundosBloqueado(correo) > 0)
    }

    @Test
    fun `RNF-05 las entradas caducadas se purgan cuando el mapa supera el limite`() {
        val pequeno = IntentosLogin(reloj, maxEntradas = 3)
        repeat(3) { pequeno.registrarIntento("caduca$it@example.com") }
        reloj.avanzar(Duration.ofMinutes(20))
        pequeno.registrarIntento("nuevo@example.com")
        assertEquals(1, pequeno.entradasEnMemoria())
        assertEquals(1, pequeno.fallosRegistrados("nuevo@example.com"))
    }
}
