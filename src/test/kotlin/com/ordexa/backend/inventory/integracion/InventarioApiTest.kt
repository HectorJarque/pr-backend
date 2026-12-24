package com.ordexa.backend.inventory.integracion

import com.ordexa.backend.support.PruebaIntegracion
import com.ordexa.backend.support.imagenDePrueba
import org.bson.Document
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.web.servlet.multipart
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals

class InventarioApiTest : PruebaIntegracion() {
    private val token by lazy { tokenAdmin() }
    private val base by lazy { "/inventarios/${inventarioAdmin()}" }

    private fun crear(nombre: String = "Tornillo", cantidad: Int = 10): String =
        pedir(HttpMethod.POST, "$base/objetos", token, """{"nombre":"$nombre","cantidad":$cantidad,"precio":1.50,"iva":21}""")
            .andExpect { status { isCreated() } }
            .leer("$.id")

    private fun salida(id: String, cantidad: String) =
        pedir(HttpMethod.POST, "$base/objetos/$id/movimientos", token, """{"tipo":"SALIDA","cantidad":$cantidad}""")

    private fun subir(id: String, archivo: ByteArray, tipo: String) =
        mvc.multipart(HttpMethod.PUT, "$base/objetos/$id/foto") {
            file(MockMultipartFile("foto", "foto", tipo, archivo))
            header("Authorization", "Bearer $token")
        }

    private fun solicitar(id: String) =
        pedir(HttpMethod.POST, "$base/objetos/$id/solicitudes-eliminacion", token, """{"motivo":"Roto"}""")

    private fun aprobar(solicitudId: String) =
        pedir(HttpMethod.POST, "$base/solicitudes-eliminacion/$solicitudId/resolucion", token, """{"decision":"APROBAR"}""")

    @Test
    fun `RF-09 crear y leer un objeto conserva sus datos`() {
        val id = crear()
        pedir(HttpMethod.GET, "$base/objetos/$id", token).andExpect {
            status { isOk() }
            jsonPath("$.cantidad") { value(10) }
            jsonPath("$.precio") { value(1.50) }
        }
        pedir(HttpMethod.GET, "/objetos/$id", token).andExpect { status { isOk() } }
    }

    @Test
    fun `RF-09 una cantidad decimal da 400`() {
        pedir(HttpMethod.POST, "$base/objetos", token, """{"nombre":"Tuerca","cantidad":1.5}""")
            .andExpect { status { isBadRequest() } }
    }

    @Test
    fun `RF-10 el PATCH cambia el nombre y rechaza la cantidad`() {
        val ruta = "$base/objetos/${crear()}"
        pedir(HttpMethod.PATCH, ruta, token, """{"nombre":"Tuerca"}""").andExpect {
            status { isOk() }
            jsonPath("$.nombre") { value("Tuerca") }
            jsonPath("$.precio") { value(1.50) }
        }
        pedir(HttpMethod.PATCH, ruta, token, """{"cantidad":3}""").andExpect { status { isBadRequest() } }
    }

    @Test
    fun `RF-21 la busqueda trata los caracteres especiales como texto`() {
        crear("Tubo (.*) $5")
        crear("Martillo")
        listOf("(.*)" to 1, "$" to 1, "MART" to 1, "zzz" to 0).forEach { (texto, total) ->
            mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("$base/objetos")
                    .param("q", texto).header("Authorization", "Bearer $token"),
            ).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.total").value(total))
        }
    }

    @Test
    fun `RF-15 subir una foto y descargarla`() {
        val id = crear()
        subir(id, imagenDePrueba(), "image/jpeg").andExpect {
            status { isOk() }
            jsonPath("$.tieneFoto") { value(true) }
        }
        pedir(HttpMethod.GET, "$base/objetos/$id/foto", token).andExpect {
            status { isOk() }
            content { contentType("image/jpeg") }
        }
    }

    @Test
    fun `RF-15 un PDF da 415 y un objeto sin foto 404`() {
        val id = crear()
        subir(id, "%PDF-1.4".toByteArray(), "application/pdf").andExpect { status { isUnsupportedMediaType() } }
        pedir(HttpMethod.GET, "$base/objetos/$id/foto", token).andExpect { status { isNotFound() } }
    }

    @Test
    fun `RF-15 mas de 10 MB da 413`() {
        subir(crear(), ByteArray(10 * 1024 * 1024 + 1), "image/jpeg").andExpect { status { isPayloadTooLarge() } }
    }

    @Test
    fun `RF-19 el QR es una imagen PNG`() {
        pedir(HttpMethod.GET, "$base/objetos/${crear()}/qr", token).andExpect {
            status { isOk() }
            content { contentType("image/png") }
        }
    }

    @Test
    fun `RNF-02 dos salidas simultaneas de 6 con stock 10 solo aceptan una`() {
        val id = crear(cantidad = 10)
        val pool = Executors.newFixedThreadPool(2)
        val listo = CountDownLatch(1)
        token
        base
        val tareas = (1..2).map {
            pool.submit(Callable {
                listo.await()
                salida(id, "6").andReturn().response.status
            })
        }
        listo.countDown()
        val estados = tareas.map { it.get(20, TimeUnit.SECONDS) }.sorted()
        pool.shutdown()

        assertEquals(listOf(200, 409), estados)
        pedir(HttpMethod.GET, "$base/objetos/$id", token).andExpect { jsonPath("$.cantidad") { value(4) } }
    }

    @Test
    fun `RF-13 aprobar elimina objeto y foto y deja el historial`() {
        val id = crear()
        subir(id, imagenDePrueba(), "image/jpeg")
        val solicitud: String = solicitar(id).andExpect { status { isCreated() } }.leer("$.id")
        solicitar(id).andExpect { status { isConflict() } }
        aprobar(solicitud).andExpect { status { isOk() } }
        aprobar(solicitud).andExpect { status { isConflict() } }

        pedir(HttpMethod.GET, "$base/objetos/$id", token).andExpect { status { isNotFound() } }
        assertEquals(0L, mongo.getCollection("fs.files").countDocuments())
        pedir(HttpMethod.GET, "$base/historial?objetoId=$id", token).andExpect {
            jsonPath("$.total") { value(2) }
            jsonPath("$.elementos[0].tipo") { value("ELIMINACION") }
            jsonPath("$.elementos[0].usuarioEmail") { value(ADMIN) }
        }
    }

    @Test
    fun `RF-21 las categorias del inventario se listan y uno ajeno da 404`() {
        pedir(HttpMethod.POST, "$base/objetos", token, """{"nombre":"Cable","categoria":"Cables"}""")
            .andExpect { status { isCreated() } }

        pedir(HttpMethod.GET, "$base/categorias", token).andExpect {
            status { isOk() }
            jsonPath("$[0]") { value("Cables") }
        }
        pedir(HttpMethod.GET, "/inventarios/${UUID.randomUUID()}/categorias", token).andExpect { status { isNotFound() } }
    }

    @Test
    fun `RF-28 la exportacion devuelve un CSV`() {
        crear()
        pedir(HttpMethod.GET, "$base/exportacion", token).andExpect {
            status { isOk() }
            content { contentTypeCompatibleWith("text/csv") }
        }
    }

    @Test
    fun `RF-14 sin sesion da 401 y un inventario ajeno 404`() {
        pedir(HttpMethod.GET, "$base/objetos").andExpect { status { isUnauthorized() } }
        pedir(HttpMethod.GET, "/inventarios/${UUID.randomUUID()}/objetos", token).andExpect { status { isNotFound() } }
    }
}
