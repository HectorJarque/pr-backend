package com.ordexa.backend.inventory.infrastructure.inbound.web.controller

import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import com.ordexa.backend.inventory.application.port.inbound.ExportarInventario
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity

@RestController
class ExportacionControlador(private val exportacion: ExportarInventario) {
    @GetMapping("/inventarios/{inventarioId}/exportacion")
    fun exportar(@PathVariable inventarioId: String, autenticacion: Authentication): ResponseEntity<ByteArray> =
        ResponseEntity.ok()
            .contentType(MediaType("text", "csv", Charsets.UTF_8))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"inventario.csv\"")
            .body(exportacion.exportarCsv(autenticacion.name, inventarioId).toByteArray(Charsets.UTF_8))
}
