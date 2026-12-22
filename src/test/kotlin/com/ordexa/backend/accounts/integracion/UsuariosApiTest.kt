package com.ordexa.backend.accounts.integracion

import com.ordexa.backend.support.PruebaIntegracion
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod

class UsuariosApiTest : PruebaIntegracion() {
    private fun pendiente(correo: String = correoNuevo()): String = registrar(correo).leer("$.id")

    private fun miembroActivo(correo: String, rol: String): String {
        val id = pendiente(correo)
        autorizar(correo)
        aprobar(id, inventarioAdmin(), rol).andExpect { status { isOk() } }
        return id
    }

    private fun anadir(inventarioId: String, correo: String, rol: String, token: String = tokenAdmin()) =
        pedir(
            HttpMethod.POST,
            "/inventarios/$inventarioId/miembros",
            token,
            """{"email":"$correo","rol":"$rol"}""",
        )

    @Test
    fun `RF-03 aprobar un correo autorizado activa la cuenta con su rol`() {
        val correo = correoNuevo()
        miembroActivo(correo, "EDITOR")

        pedir(HttpMethod.GET, "/mis-inventarios", login(correo).leer("$.token")).andExpect {
            status { isOk() }
            jsonPath("$[0].rol") { value("EDITOR") }
        }
    }

    @Test
    fun `RF-03 un correo fuera de la lista no se aprueba y sigue PENDIENTE`() {
        val correo = correoNuevo()
        val id = pendiente(correo)

        aprobar(id, inventarioAdmin(), "EDITOR").andExpect { status { isConflict() } }
        login(correo).andExpect { status { isForbidden() } }
    }

    @Test
    fun `RF-03 aprobar con rol ADMIN o sin rol da 400`() {
        val id = pendiente()
        listOf("ADMIN", "").forEach { rol ->
            aprobar(id, inventarioAdmin(), rol).andExpect { status { isBadRequest() } }
        }
    }

    @Test
    fun `RF-03 quien no es Admin no ve las cuentas pendientes`() {
        val correo = correoNuevo()
        miembroActivo(correo, "EDITOR")

        pedir(HttpMethod.GET, "/usuarios/pendientes", login(correo).leer("$.token"))
            .andExpect { status { isForbidden() } }
    }

    @Test
    fun `RF-05 el Admin cambia el rol y retira el acceso`() {
        val id = miembroActivo(correoNuevo(), "EDITOR")
        val ruta = "/inventarios/${inventarioAdmin()}/miembros/$id"

        pedir(HttpMethod.PATCH, ruta, tokenAdmin(), """{"rol":"LECTOR"}""").andExpect {
            status { isOk() }
            jsonPath("$.rol") { value("LECTOR") }
        }
        pedir(HttpMethod.DELETE, ruta, tokenAdmin()).andExpect { status { isNoContent() } }
        pedir(HttpMethod.DELETE, ruta, tokenAdmin()).andExpect { status { isNotFound() } }
    }

    @Test
    fun `RF-05 anadir a quien ya es miembro da 409`() {
        val correo = correoNuevo()
        miembroActivo(correo, "EDITOR")

        anadir(inventarioAdmin(), correo, "LECTOR").andExpect { status { isConflict() } }
    }

    @Test
    fun `RF-05 anadir una cuenta PENDIENTE da 409`() {
        val correo = correoNuevo()
        pendiente(correo)

        anadir(inventarioAdmin(), correo, "LECTOR").andExpect { status { isConflict() } }
    }

    @Test
    fun `RF-06 un Editor no gestiona miembros`() {
        val correo = correoNuevo()
        miembroActivo(correo, "EDITOR")

        pedir(HttpMethod.GET, "/inventarios/${inventarioAdmin()}/miembros", login(correo).leer("$.token"))
            .andExpect { status { isForbidden() } }
    }

    @Test
    fun `RF-14 un inventario ajeno responde 404`() {
        pedir(HttpMethod.GET, "/inventarios/no-existe/miembros", tokenAdmin())
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `RF-27 una cuenta sin sesion no ve inventarios`() {
        pedir(HttpMethod.GET, "/mis-inventarios").andExpect { status { isUnauthorized() } }
    }
}
