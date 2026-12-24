package com.ordexa.backend.inventory.infrastructure.inbound.web.controller

import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import com.ordexa.backend.inventory.application.port.inbound.GestionarObjetos
import com.ordexa.backend.inventory.infrastructure.inbound.web.dto.PeticionCrearObjeto
import com.ordexa.backend.inventory.infrastructure.inbound.web.mapper.aComando
import com.ordexa.backend.inventory.infrastructure.inbound.web.mapper.aComandoEdicion
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

@RestController
class ObjetosControlador(private val objetos: GestionarObjetos) {
    @GetMapping("/inventarios/{inventarioId}/objetos")
    fun listar(
        @PathVariable inventarioId: String,
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) categoria: String?,
        @RequestParam(required = false) pagina: Int?,
        @RequestParam(required = false) tamano: Int?,
        autenticacion: Authentication,
    ) = objetos.listar(autenticacion.name, inventarioId, q, categoria, pagina, tamano)

    @GetMapping("/inventarios/{inventarioId}/categorias")
    fun categorias(@PathVariable inventarioId: String, autenticacion: Authentication) =
        objetos.categorias(autenticacion.name, inventarioId)

    @PostMapping("/inventarios/{inventarioId}/objetos")
    fun crear(
        @PathVariable inventarioId: String,
        @RequestBody peticion: PeticionCrearObjeto,
        autenticacion: Authentication,
    ) = ResponseEntity.status(HttpStatus.CREATED)
        .body(objetos.crear(peticion.aComando(autenticacion.name, inventarioId)))

    @GetMapping("/inventarios/{inventarioId}/objetos/{id}")
    fun ficha(@PathVariable inventarioId: String, @PathVariable id: String, autenticacion: Authentication) =
        objetos.ficha(autenticacion.name, inventarioId, id)

    @PatchMapping("/inventarios/{inventarioId}/objetos/{id}")
    fun editar(
        @PathVariable inventarioId: String,
        @PathVariable id: String,
        @RequestBody cambios: Map<String, Any?>,
        autenticacion: Authentication,
    ) = objetos.editar(cambios.aComandoEdicion(autenticacion.name, inventarioId, id))

    @GetMapping("/objetos/{id}")
    fun buscar(@PathVariable id: String, autenticacion: Authentication) =
        objetos.buscarEnMisInventarios(autenticacion.name, id)
}
