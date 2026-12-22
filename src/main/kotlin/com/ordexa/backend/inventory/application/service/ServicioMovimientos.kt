package com.ordexa.backend.inventory.application.service

import com.ordexa.backend.inventory.application.command.ComandoMovimiento
import com.ordexa.backend.inventory.application.dto.ResultadoObjeto
import com.ordexa.backend.inventory.application.mapper.aResultado
import com.ordexa.backend.inventory.application.port.inbound.RegistrarMovimiento
import com.ordexa.backend.inventory.application.port.outbound.RepositorioHistorial
import com.ordexa.backend.inventory.application.port.outbound.RepositorioObjetos
import com.ordexa.backend.inventory.domain.exception.CodigosInventario
import com.ordexa.backend.inventory.domain.model.RegistroHistorial
import com.ordexa.backend.inventory.domain.model.TipoMovimiento
import com.ordexa.backend.inventory.domain.model.TipoRegistro
import com.ordexa.backend.inventory.domain.service.ReglasObjeto
import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import java.time.Clock
import java.util.UUID

class ServicioMovimientos(
    private val objetos: RepositorioObjetos,
    private val historial: RepositorioHistorial,
    private val acceso: AccesoInventario,
    private val reloj: Clock,
) : RegistrarMovimiento {
    override fun mover(comando: ComandoMovimiento): ResultadoObjeto {
        acceso.exigirEdicion(comando.usuarioId, comando.inventarioId)
        val objeto = acceso.objeto(comando.inventarioId, comando.objetoId)
        val tipo = TipoMovimiento.entries.firstOrNull { it.name.equals(comando.tipo, ignoreCase = true) }
        val cantidad = comando.cantidad?.let { ReglasObjeto.enteroEntre(it, 1, ReglasObjeto.MOVIMIENTO_MAXIMO) }
        if (tipo == null || cantidad == null) {
            val campos = listOfNotNull("tipo".takeIf { tipo == null }, "cantidad".takeIf { cantidad == null })
            throw ErrorValidacion(CodigosInventario.DATOS_NO_VALIDOS, "El movimiento no es válido", campos)
        }
        val delta = if (tipo == TipoMovimiento.ENTRADA) cantidad else -cantidad
        val actualizado = objetos.ajustarStock(objeto.id, delta) ?: rechazar(objeto.id, tipo)
        historial.anadir(
            RegistroHistorial(
                id = UUID.randomUUID().toString(),
                inventarioId = actualizado.inventarioId,
                tipo = TipoRegistro.valueOf(tipo.name),
                objetoId = actualizado.id,
                objetoNombre = actualizado.nombre,
                cantidad = cantidad,
                stockResultante = actualizado.cantidad,
                motivo = null,
                usuarioId = comando.usuarioId,
                usuarioEmail = acceso.correo(comando.usuarioId),
                fecha = reloj.instant(),
            ),
        )
        return actualizado.aResultado()
    }

    private fun rechazar(objetoId: String, tipo: TipoMovimiento): Nothing {
        if (objetos.buscarPorId(objetoId) == null) acceso.noEncontrado()
        if (tipo == TipoMovimiento.SALIDA) {
            throw Conflicto(CodigosInventario.STOCK_INSUFICIENTE, "No hay stock suficiente")
        }
        throw ErrorValidacion(CodigosInventario.DATOS_NO_VALIDOS, "Se supera el stock máximo", listOf("cantidad"))
    }
}
