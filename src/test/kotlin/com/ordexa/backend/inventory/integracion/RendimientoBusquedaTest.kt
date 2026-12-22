package com.ordexa.backend.inventory.integracion

import com.ordexa.backend.inventory.domain.model.Objeto
import com.ordexa.backend.inventory.domain.service.ReglasObjeto
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.mapper.aDocumento
import com.ordexa.backend.support.PruebaIntegracion
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import java.time.Instant
import java.util.UUID
import kotlin.system.measureTimeMillis
import kotlin.test.assertTrue

class RendimientoBusquedaTest : PruebaIntegracion() {
    @Test
    fun `RNF-07 con 1000 objetos la mediana de la busqueda es menor de 500 ms`() {
        val inventario = inventarioAdmin()
        val token = tokenAdmin()
        val ahora = Instant.now()
        val objetos = (1..1000).map {
            val nombre = if (it % 10 == 0) "Tornillo $it" else "Pieza $it"
            Objeto(
                UUID.randomUUID().toString(), inventario, nombre, ReglasObjeto.normalizar(nombre), "",
                null, null, it, null, null, null, ahora, ahora,
            ).aDocumento()
        }
        mongo.insertAll(objetos)

        val tiempos = (1..20).map {
            measureTimeMillis {
                pedir(HttpMethod.GET, "/inventarios/$inventario/objetos?q=tornillo", token).andExpect {
                    status { isOk() }
                    jsonPath("$.total") { value(100) }
                }
            }
        }.sorted()
        val mediana = (tiempos[9] + tiempos[10]) / 2

        println("RNF-07 mediana=$mediana ms, minimo=${tiempos.first()} ms, maximo=${tiempos.last()} ms")
        assertTrue(mediana < 500, "La mediana fue de $mediana ms")
    }
}
