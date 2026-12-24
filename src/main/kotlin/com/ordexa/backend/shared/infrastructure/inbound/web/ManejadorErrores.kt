package com.ordexa.backend.shared.infrastructure.inbound.web

import com.ordexa.backend.shared.domain.exception.CargaDemasiadoGrande
import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.FormatoNoAdmitido
import com.ordexa.backend.shared.domain.exception.ServidorOcupado
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.multipart.support.MissingServletRequestPartException
import com.ordexa.backend.shared.domain.exception.DemasiadasPeticiones
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.ExcepcionDominio
import com.ordexa.backend.shared.domain.exception.NoAutenticado
import com.ordexa.backend.shared.domain.exception.NoEncontrado
import com.ordexa.backend.shared.domain.exception.SinPermiso
import org.springframework.http.ResponseEntity
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.servlet.resource.NoResourceFoundException
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ManejadorErrores {

    @ExceptionHandler(ExcepcionDominio::class)
    fun alFallarElDominio(e: ExcepcionDominio): ResponseEntity<ErrorApi> {
        val estado = when (e) {
            is ErrorValidacion -> 400
            is NoAutenticado -> 401
            is SinPermiso -> 403
            is NoEncontrado -> 404
            is Conflicto -> 409
            is DemasiadasPeticiones -> 429
            is CargaDemasiadoGrande -> 413
            is FormatoNoAdmitido -> 415
            is ServidorOcupado -> 503
            else -> 500
        }
        val campos = if (e is ErrorValidacion) e.campos else emptyList()
        val respuesta = ResponseEntity.status(estado)
        if (e is DemasiadasPeticiones) respuesta.header("Retry-After", e.segundosEspera.toString())
        return respuesta.body(ErrorApi(e.codigo, e.message ?: "", campos))
    }

    @ExceptionHandler(NoResourceFoundException::class)
    fun alPedirUnaRutaQueNoExiste(e: NoResourceFoundException): ResponseEntity<ErrorApi> =
        ResponseEntity.status(404).body(ErrorApi("RUTA_NO_ENCONTRADA", "La ruta no existe"))

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun alUsarUnMetodoNoAdmitido(e: HttpRequestMethodNotSupportedException): ResponseEntity<ErrorApi> {
        val respuesta = ResponseEntity.status(405)
        e.supportedHttpMethods?.let { respuesta.allow(*it.toTypedArray()) }
        return respuesta.body(ErrorApi("METODO_NO_ADMITIDO", "La ruta no admite ese método"))
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException::class)
    fun alLlegarUnTipoDeContenidoNoAdmitido(e: HttpMediaTypeNotSupportedException): ResponseEntity<ErrorApi> =
        ResponseEntity.status(415).body(ErrorApi("TIPO_NO_ADMITIDO", "El tipo de contenido no se admite"))

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun alLlegarUnCuerpoIlegible(e: HttpMessageNotReadableException): ResponseEntity<ErrorApi> =
        ResponseEntity.status(400).body(ErrorApi("CUERPO_NO_VALIDO", "El cuerpo de la petición no es válido"))

    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun alPasarseDeTamano(e: MaxUploadSizeExceededException): ResponseEntity<ErrorApi> =
        ResponseEntity.status(413).body(ErrorApi("FOTO_DEMASIADO_PESADA", "La foto supera los 10 MB"))

    @ExceptionHandler(MethodArgumentTypeMismatchException::class, MissingServletRequestPartException::class)
    fun alLlegarUnParametroNoValido(e: Exception): ResponseEntity<ErrorApi> =
        ResponseEntity.status(400).body(ErrorApi("DATOS_NO_VALIDOS", "La petición no es válida"))
}
