package com.ordexa.backend.inventory.infrastructure.inbound.web.controller

import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import com.ordexa.backend.inventory.application.command.ComandoSubirFoto
import com.ordexa.backend.inventory.application.port.inbound.GestionarFotos
import org.springframework.http.MediaType
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/inventarios/{inventarioId}/objetos/{id}/foto")
class FotosControlador(private val fotos: GestionarFotos) {
    @PutMapping(consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun subir(
        @PathVariable inventarioId: String,
        @PathVariable id: String,
        @RequestPart("foto") foto: MultipartFile,
        autenticacion: Authentication,
    ) = fotos.subir(ComandoSubirFoto(autenticacion.name, inventarioId, id, foto.bytes, foto.contentType))

    @GetMapping(produces = [MediaType.IMAGE_JPEG_VALUE])
    fun ver(@PathVariable inventarioId: String, @PathVariable id: String, autenticacion: Authentication): ByteArray =
        fotos.ver(autenticacion.name, inventarioId, id)
}
