package com.ordexa.backend.shared.infrastructure.inbound.web

import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.DemasiadasPeticiones
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.ExcepcionDominio
import com.ordexa.backend.shared.domain.exception.NoAutenticado
import com.ordexa.backend.shared.domain.exception.NoEncontrado
import com.ordexa.backend.shared.domain.exception.SinPermiso
import org.springframework.http.ResponseEntity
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
            else -> 500
        }
        val campos = if (e is ErrorValidacion) e.campos else emptyList()
        val respuesta = ResponseEntity.status(estado)
        if (e is DemasiadasPeticiones) respuesta.header("Retry-After", e.segundosEspera.toString())
        return respuesta.body(ErrorApi(e.codigo, e.message ?: "", campos))
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun alLlegarUnCuerpoIlegible(e: HttpMessageNotReadableException): ResponseEntity<ErrorApi> =
        ResponseEntity.status(400).body(ErrorApi("CUERPO_NO_VALIDO", "El cuerpo de la petición no es válido"))
}
