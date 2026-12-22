package com.ordexa.backend.inventory.application.service

import com.ordexa.backend.inventory.application.command.ComandoSubirFoto
import com.ordexa.backend.inventory.application.dto.ResultadoObjeto
import com.ordexa.backend.inventory.application.mapper.aResultado
import com.ordexa.backend.inventory.application.port.inbound.GestionarFotos
import com.ordexa.backend.inventory.application.port.outbound.AlmacenFotos
import com.ordexa.backend.inventory.application.port.outbound.ProcesadorFotos
import com.ordexa.backend.inventory.application.port.outbound.RepositorioObjetos
import com.ordexa.backend.inventory.domain.exception.CodigosInventario
import com.ordexa.backend.shared.domain.exception.CargaDemasiadoGrande
import com.ordexa.backend.shared.domain.exception.NoEncontrado

class ServicioFotos(
    private val objetos: RepositorioObjetos,
    private val almacen: AlmacenFotos,
    private val procesador: ProcesadorFotos,
    private val acceso: AccesoInventario,
) : GestionarFotos {
    override fun subir(comando: ComandoSubirFoto): ResultadoObjeto {
        acceso.exigirEdicion(comando.usuarioId, comando.inventarioId)
        val objeto = acceso.objeto(comando.inventarioId, comando.objetoId)
        if (comando.bytes.size > BYTES_MAXIMOS) {
            throw CargaDemasiadoGrande(CodigosInventario.FOTO_DEMASIADO_PESADA, "La foto supera los 10 MB")
        }
        val foto = procesador.procesar(comando.bytes, comando.tipo)
        val fotoId = almacen.guardar(foto.bytes)
        if (!objetos.cambiarFoto(objeto.id, fotoId)) {
            almacen.borrar(fotoId)
            acceso.noEncontrado()
        }
        objeto.fotoId?.let(almacen::borrar)
        return objeto.copy(fotoId = fotoId).aResultado()
    }

    override fun ver(usuarioId: String, inventarioId: String, objetoId: String): ByteArray {
        acceso.exigirMiembro(usuarioId, inventarioId)
        val objeto = acceso.objeto(inventarioId, objetoId)
        return objeto.fotoId?.let(almacen::leer)
            ?: throw NoEncontrado(CodigosInventario.FOTO_NO_ENCONTRADA, "El objeto no tiene foto")
    }

    companion object {
        const val BYTES_MAXIMOS = 10 * 1024 * 1024
    }
}
