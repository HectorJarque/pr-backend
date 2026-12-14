package org.example.backend.prueba.fotos

import org.bson.Document
import org.bson.types.ObjectId
import org.example.backend.prueba.fotos.FotoInvalidaException
import org.example.backend.prueba.fotos.PruebaFotosController
import org.example.backend.prueba.fotos.RespuestaSubida
import org.example.backend.prueba.fotos.RegistroPruebas
import org.junit.jupiter.api.AfterEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.context.ActiveProfiles
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Pruebas P2, P5 y P7 de la tarea 6. Usan la MongoDB REAL del servidor: el tunel SSH debe estar abierto
 * y config/application-prueba.properties debe existir.
 */
@SpringBootTest
@ActiveProfiles("prueba")
class GridFsPruebaTest {
    @Autowired lateinit var controlador: PruebaFotosController
    @Autowired lateinit var mongo: MongoTemplate

    private val creadas = mutableListOf<String>()

    @AfterEach
    fun limpiar() {
        creadas.forEach {
            try {
                controlador.borrar(it)
            } catch (e: FotoInvalidaException) {
                // ya estaba borrada por la propia prueba
            }
        }
        creadas.clear()
    }

    private fun foto(): ByteArray {
        val archivo = File("src/test/resources/fotos/foto-movil.jpg")
        check(archivo.exists()) { "Falta ${archivo.path}. Copia ahi la foto de prueba." }
        return archivo.readBytes()
    }

    private fun subir(bytes: ByteArray): RespuestaSubida {
        val respuesta = controlador.subir(MockMultipartFile("foto", "foto.jpg", "image/jpeg", bytes))
        assertEquals(HttpStatus.CREATED, respuesta.statusCode)
        return respuesta.body!!.also { creadas.add(it.id) }
    }

    @Test
    fun `RF-15 P2 la foto guardada se lee de vuelta con el mismo tamano`() {
        val original = foto()
        val subida = subir(original)
        val lectura = controlador.leer(subida.id)
        RegistroPruebas.anotar(
            "P2 original=${original.size} B, guardada=${subida.bytesGuardados} B, leida=${lectura.body!!.size} B, ${subida.milisegundos} ms",
        )
        assertEquals(HttpStatus.OK, lectura.statusCode)
        assertEquals(MediaType.IMAGE_JPEG, lectura.headers.contentType)
        assertEquals(subida.bytesGuardados, lectura.body!!.size)
        assertTrue(subida.bytesGuardados < original.size)
    }

    @Test
    fun `RF-15 P5 una foto de mas de 10 MB se rechaza con 413`() {
        val enorme = MockMultipartFile("foto", "grande.jpg", "image/jpeg", ByteArray(10 * 1024 * 1024 + 1))
        val e = assertFailsWith<FotoInvalidaException> { controlador.subir(enorme) }
        RegistroPruebas.anotar("P5 foto de 10 MB + 1 byte: ${e.estado} ${e.codigo}")
        assertEquals(413, e.estado)
    }

    @Test
    fun `RF-13 P7 borrar una foto elimina su archivo y sus trozos`() {
        val subida = subir(foto())
        val id = ObjectId(subida.id)
        val archivos = mongo.getCollection("prueba_fotos.files")
        val trozos = mongo.getCollection("prueba_fotos.chunks")
        assertEquals(1L, archivos.countDocuments(Document("_id", id)))
        val trozosAntes = trozos.countDocuments(Document("files_id", id))
        assertTrue(trozosAntes >= 1)

        assertEquals(HttpStatus.NO_CONTENT, controlador.borrar(subida.id).statusCode)

        val archivosDespues = archivos.countDocuments(Document("_id", id))
        val trozosDespues = trozos.countDocuments(Document("files_id", id))
        RegistroPruebas.anotar("P7 trozos antes=$trozosAntes, despues: archivos=$archivosDespues trozos=$trozosDespues")
        assertEquals(0L, archivosDespues)
        assertEquals(0L, trozosDespues)
    }

    @Test
    fun `RF-16 una foto que no existe da 404 y un id mal formado da 400`() {
        assertEquals(404, assertFailsWith<FotoInvalidaException> { controlador.leer(ObjectId().toHexString()) }.estado)
        assertEquals(400, assertFailsWith<FotoInvalidaException> { controlador.leer("esto-no-es-un-id") }.estado)
    }
}
