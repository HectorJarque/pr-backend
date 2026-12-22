package com.ordexa.backend.accounts.application

import com.ordexa.backend.accounts.application.command.ComandoLogin
import com.ordexa.backend.shared.domain.exception.DemasiadasPeticiones
import com.ordexa.backend.shared.domain.exception.NoAutenticado
import com.ordexa.backend.support.Escenario
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

class ServicioSesionConcurrenciaTest {
    private val escenario = Escenario()

    @Test
    fun `RNF-05 con cien intentos a la vez solo se comprueban cinco contrasenas`() {
        escenario.usuario("test.user@example.com")
        val hilos = 100
        val pool = Executors.newFixedThreadPool(hilos)
        val salida = CountDownLatch(1)
        val tareas = (1..hilos).map {
            pool.submit(Callable {
                salida.await()
                runCatching {
                    escenario.sesion.iniciar(ComandoLogin("test.user@example.com", "contrasena-incorrecta"))
                }.exceptionOrNull()
            })
        }
        salida.countDown()
        val errores = tareas.map { it.get(10, TimeUnit.SECONDS) }
        pool.shutdown()

        assertEquals(5, errores.count { it is NoAutenticado })
        assertEquals(95, errores.count { it is DemasiadasPeticiones })
    }
}
