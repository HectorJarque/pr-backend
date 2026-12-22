package com.ordexa.backend.accounts.integracion

import com.ordexa.backend.support.PruebaIntegracion
import org.bson.Document
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

class AccesoApiTest : PruebaIntegracion() {
    @Autowired
    private lateinit var codificador: JwtEncoder

    @Test
    fun `RF-01 registrar un correo valido crea una cuenta PENDIENTE`() {
        val correo = correoNuevo()
        registrar(correo).andExpect {
            status { isCreated() }
            jsonPath("$.email") { value(correo) }
            jsonPath("$.estado") { value("PENDIENTE") }
        }
    }

    @Test
    fun `RF-01 un correo mal formado o una contrasena corta dan 400`() {
        registrar("sin-arroba", "corta").andExpect {
            status { isBadRequest() }
            jsonPath("$.campos[0]") { value("email") }
            jsonPath("$.campos[1]") { value("contrasena") }
        }
    }

    @Test
    fun `RF-01 un correo ya registrado da 409`() {
        val correo = correoNuevo()
        registrar(correo)
        registrar(correo).andExpect { status { isConflict() } }
    }

    @Test
    fun `RNF-01 la base de datos guarda un hash y la respuesta no devuelve la contrasena`() {
        val correo = correoNuevo()
        val respuesta = registrar(correo).andReturn().response.contentAsString
        val guardado = mongo.getCollection("usuarios").find(Document("email", correo)).first()!!

        assertNotEquals(CLAVE, guardado.getString("passwordHash"))
        assertFalse(respuesta.contains(CLAVE))
    }

    @Test
    fun `RF-02 una cuenta PENDIENTE no puede entrar`() {
        val correo = correoNuevo()
        registrar(correo)
        login(correo).andExpect {
            status { isForbidden() }
            jsonPath("$.codigo") { value("CUENTA_PENDIENTE") }
        }
    }

    @Test
    fun `RF-04 el admin entra y recibe un token`() {
        login(ADMIN, CLAVE_ADMIN).andExpect {
            status { isOk() }
            jsonPath("$.token") { isNotEmpty() }
        }
    }

    @Test
    fun `RF-04 contrasena incorrecta y correo inexistente dan el mismo 401`() {
        listOf(login(ADMIN, "contrasena-incorrecta"), login(correoNuevo())).forEach {
            it.andExpect {
                status { isUnauthorized() }
                jsonPath("$.codigo") { value("CREDENCIALES_INCORRECTAS") }
            }
        }
    }

    @Test
    fun `RNF-05 tras cinco fallos el sexto intento da 429`() {
        val correo = correoNuevo()
        repeat(5) { login(correo).andExpect { status { isUnauthorized() } } }
        login(correo).andExpect {
            status { isTooManyRequests() }
            header { exists("Retry-After") }
        }
    }

    @Test
    fun `RF-04 una ruta protegida sin token da 401`() {
        pedir(HttpMethod.GET, "/mis-inventarios").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `RNF-04 un token manipulado da 401`() {
        val token = tokenAdmin()
        val corte = token.lastIndexOf('.') + 1
        val otro = if (token[corte] == 'A') 'B' else 'A'
        val manipulado = token.substring(0, corte) + otro + token.substring(corte + 1)

        pedir(HttpMethod.GET, "/mis-inventarios", manipulado).andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `RNF-04 un token caducado da 401`() {
        val datos = JwtClaimsSet.builder()
            .issuer("ordexa")
            .subject("usuario-de-prueba")
            .issuedAt(Instant.now().minusSeconds(7200))
            .expiresAt(Instant.now().minusSeconds(3600))
            .build()
        val cabecera = JwsHeader.with(MacAlgorithm.HS256).build()
        val token = codificador.encode(JwtEncoderParameters.from(cabecera, datos)).tokenValue

        pedir(HttpMethod.GET, "/mis-inventarios", token).andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `RF-08 ejecutar la semilla dos veces no duplica nada`() {
        sembrarAdmin()

        listOf("usuarios", "listaAutorizada", "inventarios", "membresias").forEach {
            assertEquals(1L, mongo.getCollection(it).countDocuments(), it)
        }
    }
}
