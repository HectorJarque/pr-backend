package com.ordexa.backend.inventory.application.port.inbound

import com.ordexa.backend.inventory.application.command.*
import com.ordexa.backend.inventory.application.dto.ResultadoObjeto
import com.ordexa.backend.inventory.application.dto.ResultadoRegistro
import com.ordexa.backend.inventory.application.dto.ResultadoSolicitud
import com.ordexa.backend.shared.domain.model.Pagina

interface GestionarObjetos {
    fun crear(comando: ComandoCrearObjeto): ResultadoObjeto
    fun editar(comando: ComandoEditarObjeto): ResultadoObjeto
    fun ficha(usuarioId: String, inventarioId: String, objetoId: String): ResultadoObjeto
    fun buscarEnMisInventarios(usuarioId: String, objetoId: String): ResultadoObjeto
    fun listar(
        usuarioId: String,
        inventarioId: String,
        texto: String?,
        categoria: String?,
        pagina: Int?,
        tamano: Int?,
    ): Pagina<ResultadoObjeto>
    fun categorias(usuarioId: String, inventarioId: String): List<String>
}

interface GestionarFotos {
    fun subir(comando: ComandoSubirFoto): ResultadoObjeto
    fun ver(usuarioId: String, inventarioId: String, objetoId: String): ByteArray
}

interface RegistrarMovimiento {
    fun mover(comando: ComandoMovimiento): ResultadoObjeto
}

interface GestionarSolicitudes {
    fun solicitar(comando: ComandoSolicitarEliminacion): ResultadoSolicitud
    fun listar(usuarioId: String, inventarioId: String, estado: String?): List<ResultadoSolicitud>
    fun resolver(comando: ComandoResolverSolicitud): ResultadoSolicitud
}

interface ConsultarHistorial {
    fun listar(
        usuarioId: String,
        inventarioId: String,
        objetoId: String?,
        pagina: Int?,
        tamano: Int?,
    ): Pagina<ResultadoRegistro>
}

interface GenerarQrObjeto {
    fun generar(usuarioId: String, inventarioId: String, objetoId: String): ByteArray
}

interface VerExpositor {
    fun ver(usuarioId: String, inventarioId: String, pagina: Int?, tamano: Int?): Pagina<ResultadoObjeto>
}

interface ExportarInventario {
    fun exportarCsv(usuarioId: String, inventarioId: String): String
}
