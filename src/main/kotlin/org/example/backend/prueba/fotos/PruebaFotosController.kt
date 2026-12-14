package org.example.backend.prueba.fotos

import org.bson.types.ObjectId
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.multipart.MultipartFile

data class RespuestaSubida(
    val id: String,
    val bytesOriginal: Long,
    val bytesGuardados: Int,
    val ancho: Int,
    val alto: Int,
    val calidad: Double,
    val cabeEnLimite: Boolean,
    val milisegundos: Long,
)

/** Mismo formato de error que la tarea 8. */
data class ErrorApi(val codigo: String, val mensaje: String, val campos: List<String> = emptyList())

@RestController
@RequestMapping("/prueba/fotos")
@Profile("prueba")
class PruebaFotosController(private val almacen: AlmacenFotosGridFs) {
    private val procesador = FotoProcesador()

    @PostMapping(consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun subir(@RequestParam("foto") foto: MultipartFile): ResponseEntity<RespuestaSubida> {
        // Se comprueba aqui y no solo en la configuracion de Spring, para que tambien se pueda probar sin servidor
        if (foto.size > LIMITE_ENTRADA) {
            throw FotoInvalidaException(413, "FOTO_DEMASIADO_PESADA", "La foto supera los 10 MB.")
        }
        val inicio = System.nanoTime()
        val resultado = procesador.procesar(foto.bytes, foto.contentType)
        val id = almacen.guardar(
            resultado.bytes,
            mapOf("ancho" to resultado.ancho, "alto" to resultado.alto, "calidad" to resultado.calidad),
        )
        val ms = (System.nanoTime() - inicio) / 1_000_000
        return ResponseEntity.status(HttpStatus.CREATED).body(
            RespuestaSubida(
                id.toHexString(), foto.size, resultado.bytes.size, resultado.ancho,
                resultado.alto, resultado.calidad, resultado.cabeEnLimite, ms,
            ),
        )
    }

    @GetMapping("/{id}")
    fun leer(@PathVariable id: String): ResponseEntity<ByteArray> {
        val bytes = almacen.leer(idValido(id)) ?: throw noExiste()
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(bytes)
    }

    @DeleteMapping("/{id}")
    fun borrar(@PathVariable id: String): ResponseEntity<Void> {
        if (!almacen.borrar(idValido(id))) throw noExiste()
        return ResponseEntity.noContent().build()
    }

    private fun idValido(id: String): ObjectId {
        if (!ObjectId.isValid(id)) throw FotoInvalidaException(400, "ID_INVALIDO", "El identificador no es valido.")
        return ObjectId(id)
    }

    private fun noExiste() = FotoInvalidaException(404, "FOTO_NO_ENCONTRADA", "La foto no existe.")

    private companion object {
        const val LIMITE_ENTRADA = 10L * 1024 * 1024 // RF-15 (propuesta)
    }
}

@RestControllerAdvice
@Profile("prueba")
class PruebaErrores {
    @ExceptionHandler(FotoInvalidaException::class)
    fun alFallar(e: FotoInvalidaException): ResponseEntity<ErrorApi> =
        ResponseEntity.status(e.estado).body(ErrorApi(e.codigo, e.message ?: ""))
}
