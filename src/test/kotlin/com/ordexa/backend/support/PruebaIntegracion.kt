package com.ordexa.backend.support

import com.jayway.jsonpath.JsonPath
import com.ordexa.backend.accounts.application.command.AdminSemilla
import com.ordexa.backend.accounts.application.port.inbound.SembrarAdministradores
import org.bson.Document
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.request
import java.util.UUID

/** Arranca la aplicación contra `ordexa_test`. Necesita el túnel y `config/application-test.properties`. */
@SpringBootTest(
    properties = [
        "ordexa.token.secreto=secreto-solo-para-tests-0123456789abcdef",
        "ordexa.semilla.administradores[0].correo=admin.test@example.com",
        "ordexa.semilla.administradores[0].contrasena=contrasena-admin-test",
    ],
)
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class PruebaIntegracion {
    @Autowired
    protected lateinit var mvc: MockMvc

    @Autowired
    protected lateinit var mongo: MongoTemplate

    @Autowired
    protected lateinit var semilla: SembrarAdministradores

    @BeforeEach
    fun prepararBase() {
        check(mongo.db.name == "ordexa_test") { "Los tests solo pueden borrar datos de ordexa_test" }
        listOf(
            "usuarios", "listaAutorizada", "inventarios", "membresias",
            "objetos", "historial", "solicitudesEliminacion", "fs.files", "fs.chunks",
        ).forEach {
            mongo.getCollection(it).deleteMany(Document())
        }
        sembrarAdmin()
    }

    protected fun sembrarAdmin() =
        semilla.sembrar(listOf(AdminSemilla(ADMIN, CLAVE_ADMIN, "Inventario de prueba")))

    protected fun correoNuevo() = "test.${UUID.randomUUID()}@example.com"

    protected fun autorizar(correo: String) {
        mongo.getCollection("listaAutorizada").insertOne(Document("email", correo))
    }

    protected fun pedir(
        metodo: HttpMethod,
        ruta: String,
        token: String? = null,
        cuerpo: String? = null,
    ): ResultActionsDsl = mvc.request(metodo, ruta) {
        if (token != null) header("Authorization", "Bearer $token")
        if (cuerpo != null) {
            contentType = MediaType.APPLICATION_JSON
            content = cuerpo
        }
    }

    protected fun credenciales(correo: String, contrasena: String) =
        """{"email":"$correo","contrasena":"$contrasena"}"""

    protected fun registrar(correo: String, contrasena: String = CLAVE) =
        pedir(HttpMethod.POST, "/auth/registro", cuerpo = credenciales(correo, contrasena))

    protected fun login(correo: String, contrasena: String = CLAVE) =
        pedir(HttpMethod.POST, "/auth/login", cuerpo = credenciales(correo, contrasena))

    protected fun <T> ResultActionsDsl.leer(ruta: String): T =
        JsonPath.read(andReturn().response.contentAsString, ruta)

    protected fun tokenAdmin(): String = login(ADMIN, CLAVE_ADMIN).leer("$.token")

    protected fun inventarioAdmin(): String =
        pedir(HttpMethod.GET, "/mis-inventarios", tokenAdmin()).leer("$[0].inventarioId")

    protected fun aprobar(usuarioId: String, inventarioId: String, rol: String, token: String = tokenAdmin()) =
        pedir(
            HttpMethod.POST,
            "/usuarios/pendientes/$usuarioId/aprobacion",
            token,
            """{"inventarioId":"$inventarioId","rol":"$rol"}""",
        )

    companion object {
        const val ADMIN = "admin.test@example.com"
        const val CLAVE_ADMIN = "contrasena-admin-test"
        const val CLAVE = "contrasena-valida"
    }
}
