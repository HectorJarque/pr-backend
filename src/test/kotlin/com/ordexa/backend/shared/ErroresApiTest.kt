package com.ordexa.backend.shared

import com.ordexa.backend.support.PruebaIntegracion
import org.springframework.http.HttpMethod
import kotlin.test.Test

class ErroresApiTest : PruebaIntegracion() {
    private val token by lazy { tokenAdmin() }

    @Test
    fun `RF-06 una ruta que no existe responde con el formato comun`() {
        pedir(HttpMethod.GET, "/no-existe", token).andExpect {
            status { isNotFound() }
            jsonPath("$.codigo") { value("RUTA_NO_ENCONTRADA") }
            jsonPath("$.campos") { isEmpty() }
        }
    }

    @Test
    fun `RF-23 un metodo no admitido responde 405 con el formato comun`() {
        pedir(HttpMethod.DELETE, "/mis-inventarios", token).andExpect {
            status { isMethodNotAllowed() }
            jsonPath("$.codigo") { value("METODO_NO_ADMITIDO") }
        }
    }

    @Test
    fun `RF-06 una ruta que no existe sin sesion sigue siendo 401`() {
        pedir(HttpMethod.GET, "/no-existe").andExpect { status { isUnauthorized() } }
    }
}
