package com.ordexa.backend.accounts.integracion

import com.ordexa.backend.support.PruebaIntegracion
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.test.context.TestPropertySource
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Los logs van en DEBUG para que aparezcan los cuerpos de las peticiones. */
@ExtendWith(OutputCaptureExtension::class)
@TestPropertySource(properties = ["logging.level.org.springframework=DEBUG", "logging.level.com.ordexa=DEBUG"])
class ContrasenasEnLogsTest : PruebaIntegracion() {
    @Test
    fun `RNF-01 la contrasena no aparece en los logs ni en los errores`(salida: CapturedOutput) {
        val correo = correoNuevo()
        val clave = "clave-que-no-debe-salir-93"
        val respuestas = listOf(
            registrar(correo, clave),
            registrar(correo, clave),
            login(correo, clave),
            login(correo, "$clave-mal"),
            login(ADMIN, CLAVE_ADMIN),
        ).map { it.andReturn().response.contentAsString }

        assertTrue(salida.all.contains("/auth/registro"), "No se han capturado las peticiones")
        listOf(clave, CLAVE_ADMIN).forEach {
            assertFalse(salida.all.contains(it), "La contraseña aparece en los logs")
            assertTrue(respuestas.none { respuesta -> respuesta.contains(it) })
        }
    }
}
