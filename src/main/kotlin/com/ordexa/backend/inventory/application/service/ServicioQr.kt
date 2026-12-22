package com.ordexa.backend.inventory.application.service

import com.ordexa.backend.inventory.application.port.inbound.GenerarQrObjeto
import com.ordexa.backend.inventory.application.port.outbound.GeneradorQr

class ServicioQr(
    private val generador: GeneradorQr,
    private val acceso: AccesoInventario,
) : GenerarQrObjeto {
    override fun generar(usuarioId: String, inventarioId: String, objetoId: String): ByteArray {
        acceso.exigirMiembro(usuarioId, inventarioId)
        return generador.generar(acceso.objeto(inventarioId, objetoId).id)
    }
}
